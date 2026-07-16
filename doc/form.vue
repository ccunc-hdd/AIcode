【区块 lcListRef】
<!-- LC_BLOCK: lcListRef -->

<div class="lc-list-container" :class="`layout-${lc_lclist_1_prop_layoutMode}`">
    <div class="lc-list-layout">
      <!-- 0. 左侧分类/部门组织树 -->
        <div 
          v-if="lc_lclist_1_prop_showTree" 
          class="lc-tree-aside" 
          :class="{ 'is-collapsed': lc_lclist_1_isTreeCollapsed }"
        >
          <div class="tree-aside-header">
            <span class="tree-aside-title">{{ lc_lclist_1_prop_treeTitle }}</span>
          </div>
          <div class="tree-aside-body">
            <el-scrollbar>
              <el-tree
                ref="lc_lclist_1_treeRef"
                :data="lc_lclist_1_treeData"
                :props="lc_lclist_1_prop_treeProps"
                node-key="id"
                :indent="0"
                :expand-on-click-node="false"
                highlight-current
                default-expand-all
                @node-click="lc_lclist_1_handleTreeNodeClick"
                class="lc-tree-component"
              />
            </el-scrollbar>
          </div>
        </div>

      <!-- 左树收缩展开拉手 -->
      <div 
        v-if="lc_lclist_1_prop_showTree"
        class="tree-toggle-handle" 
        :class="{ 'is-collapsed': lc_lclist_1_isTreeCollapsed }"
        @click="lc_lclist_1_isTreeCollapsed = !lc_lclist_1_isTreeCollapsed"
      >
        <el-icon><component :is="lc_lclist_1_isTreeCollapsed ? 'ArrowRight' : 'ArrowLeft'" /></el-icon>
      </div>

      <!-- 右侧核心列表及表单展示 -->
      <div class="lc-list-main">
        <!-- 1. 顶部查询过滤面板 -->
        <el-form :model="lc_lclist_1_queryParams" ref="queryFormRef" :inline="true" v-if="lc_lclist_1_showSearch && lc_lclist_1_queryColumns.length > 0" class="query-form">
          <el-form-item
            v-for="col in lc_lclist_1_queryColumns.filter(col => col.columnName !== lc_lclist_1_prop_treeRelationField).slice(0, 3)"
            :key="col.columnName"
            :label="col.columnComment"
            :prop="col.columnName"
          >
            <!-- 级联选择条件搜索 -->
            <el-cascader
              v-if="col.componentType === 'cascader'"
              v-model="lc_lclist_1_queryParams[col.columnName]"
              :options="lc_lclist_1_fieldOptions[col.columnName] || []"
              :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }"
              :placeholder="'请选择' + col.columnComment"
              clearable
              style="width: 200px"
            />
            <!-- 下拉或备选项条件搜索 -->
            <el-select
              v-else-if="lc_lclist_1_isOptionsField(col)"
              v-model="lc_lclist_1_queryParams[col.columnName]"
              :placeholder="'请选择' + col.columnComment"
              clearable
              style="width: 200px"
            >
              <el-option
                v-for="opt in lc_lclist_1_fieldOptions[col.columnName] || []"
                :key="opt.id !== undefined ? opt.id : opt.value"
                :label="opt.label || opt.name"
                :value="opt.id !== undefined ? opt.id : opt.value"
              />
            </el-select>
            <!-- 日期条件选择 -->
            <el-date-picker
              v-else-if="col.componentType === 'date' || col.componentType === 'date-picker'"
              v-model="lc_lclist_1_queryParams[col.columnName]"
              type="date"
              value-format="YYYY-MM-DD"
              placeholder="选择日期"
              style="width: 200px"
            />
            <!-- 日期时间条件选择 -->
            <el-date-picker
              v-else-if="col.componentType === 'datetime' || col.componentType === 'datetime-picker'"
              v-model="lc_lclist_1_queryParams[col.columnName]"
              type="datetime"
              value-format="YYYY-MM-DD HH:mm:ss"
              placeholder="选择日期时间"
              style="width: 200px"
            />
            <!-- 时间条件选择 -->
            <el-time-picker
              v-else-if="col.componentType === 'time-picker'"
              v-model="lc_lclist_1_queryParams[col.columnName]"
              value-format="HH:mm:ss"
              placeholder="选择时间"
              style="width: 200px"
            />
            <!-- 固定时间点选择 -->
            <el-time-select
              v-else-if="col.componentType === 'time-select'"
              v-model="lc_lclist_1_queryParams[col.columnName]"
              placeholder="选择时间"
              style="width: 200px"
            />
            <!-- 默认普通文本搜索 -->
            <el-input
              v-else
              v-model="lc_lclist_1_queryParams[col.columnName]"
              :placeholder="'请输入' + col.columnComment"
              clearable
              style="width: 200px"
              @keyup.enter="lc_lclist_1_handleQuery"
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="Search" @click="lc_lclist_1_handleQuery">搜索</el-button>
            <el-button icon="Refresh" @click="lc_lclist_1_resetQuery">重置</el-button>
            <el-button type="info" plain icon="Search" @click="lc_lclist_1_showAdvancedQuery = true" v-if="lc_lclist_1_prop_showAdvanced && lc_lclist_1_queryColumns.length > 3">高级搜索</el-button>
          </el-form-item>
        </el-form>

        <!-- 2. 工具栏 -->
        <div v-if="lc_lclist_1_prop_showToolbar" class="table-toolbar">
          <div class="toolbar-left-actions">
            <slot name="toolbar" :selectedRows="lc_lclist_1_selectedRows">
              <el-button type="primary" icon="Plus" @click="lc_lclist_1_handleAdd" v-if="lc_lclist_1_canOperate && lc_lclist_1_getButtonTypes(lc_lclist_1_normalizedToolbarButtons).includes('add')">
                {{ lc_lclist_1_normalizedToolbarButtons.find(b => b.type === 'add')?.label || '新增' }}
              </el-button>
              <el-button type="success" plain icon="Edit" :disabled="lc_lclist_1_selectedRows.length !== 1" @click="lc_lclist_1_handleEdit(lc_lclist_1_selectedRows[0])" v-if="lc_lclist_1_canOperate && lc_lclist_1_getButtonTypes(lc_lclist_1_normalizedToolbarButtons).includes('edit')">
                {{ lc_lclist_1_normalizedToolbarButtons.find(b => b.type === 'edit')?.label || '修改' }}
              </el-button>
              <el-button type="primary" plain icon="DocumentCopy" :disabled="lc_lclist_1_selectedRows.length !== 1" @click="lc_lclist_1_handleToolbarCopy" v-if="lc_lclist_1_canOperate && lc_lclist_1_getButtonTypes(lc_lclist_1_normalizedToolbarButtons).includes('copy')">
                {{ lc_lclist_1_normalizedToolbarButtons.find(b => b.type === 'copy')?.label || '复制' }}
              </el-button>
              <el-button type="danger" icon="Delete" :disabled="lc_lclist_1_selectedRows.length === 0" @click="lc_lclist_1_handleBatchDelete" v-if="lc_lclist_1_canOperate && lc_lclist_1_getButtonTypes(lc_lclist_1_normalizedToolbarButtons).includes('batchDelete')">
                {{ lc_lclist_1_normalizedToolbarButtons.find(b => b.type === 'batchDelete')?.label || '批量删除' }}
              </el-button>
              <el-button type="success" plain icon="Promotion" :disabled="lc_lclist_1_selectedRows.length === 0" @click="lc_lclist_1_handleBatchSubmitReview" v-if="lc_lclist_1_canOperate && lc_lclist_1_hasAuditStatus && lc_lclist_1_getButtonTypes(lc_lclist_1_normalizedToolbarButtons).includes('batchSubmitReview')">
                {{ lc_lclist_1_normalizedToolbarButtons.find(b => b.type === 'batchSubmitReview')?.label || '批量提审' }}
              </el-button>
              <el-button type="warning" plain icon="Checked" :disabled="lc_lclist_1_selectedRows.length === 0" @click="lc_lclist_1_handleBatchAudit" v-if="lc_lclist_1_canOperate && lc_lclist_1_hasAuditStatus && lc_lclist_1_getButtonTypes(lc_lclist_1_normalizedToolbarButtons).includes('batchAudit')">
                {{ lc_lclist_1_normalizedToolbarButtons.find(b => b.type === 'batchAudit')?.label || '批量审核' }}
              </el-button>
              <el-button type="info" plain icon="Upload" @click="lc_lclist_1_handleImport" v-if="lc_lclist_1_canOperate && lc_lclist_1_getButtonTypes(lc_lclist_1_normalizedToolbarButtons).includes('import')">
                {{ lc_lclist_1_normalizedToolbarButtons.find(b => b.type === 'import')?.label || '导入' }}
              </el-button>
              <el-button type="warning" icon="Download" @click="lc_lclist_1_handleExport" v-if="lc_lclist_1_canOperate && lc_lclist_1_getButtonTypes(lc_lclist_1_normalizedToolbarButtons).includes('export')">
                {{ lc_lclist_1_normalizedToolbarButtons.find(b => b.type === 'export')?.label || '导出' }}
              </el-button>
              <el-button type="primary" plain icon="Operation" @click="lc_lclist_1_showBatchDialog = true" v-if="lc_lclist_1_canOperate && lc_lclist_1_getButtonTypes(lc_lclist_1_normalizedToolbarButtons).includes('batchEdit')">
                {{ lc_lclist_1_normalizedToolbarButtons.find(b => b.type === 'batchEdit')?.label || '批量修改' }}
              </el-button>
            </slot>
          </div>
          <right-toolbar v-model:showSearch="lc_lclist_1_showSearch" @queryTable="lc_lclist_1_getList" />
        </div>

        <!-- 3. 核心数据呈现区 -->
        <div class="data-view-wrapper" v-loading="lc_lclist_1_loading">
          <!-- 卡片单列布局模式 -->
          <el-row :gutter="20" class="card-view-list">
            <el-col
              v-for="row in lc_lclist_1_dataList"
              :key="row.id"
              :xs="24"
              :sm="24"
              :md="24"
              :lg="24"
              style="margin-bottom: 20px;"
            >
              <el-card shadow="hover" class="lc-card-item" :class="{ 'card-selected': lc_lclist_1_isSelected(row) }">
                <div class="card-content-click-area" @click="lc_lclist_1_handleCardClick(row)" style="cursor: pointer;">
                  <div class="card-header-title" style="font-weight: bold; font-size: 15px; border-bottom: 1px solid var(--el-border-color-light); padding-bottom: 8px;">
                    {{ lc_lclist_1_listColumns.length > 0 ? (lc_lclist_1_isOptionsField(lc_lclist_1_listColumns[0]) ? lc_lclist_1_getLabel(lc_lclist_1_fieldOptions[lc_lclist_1_listColumns[0].columnName], row[lc_lclist_1_listColumns[0].columnName]) : (row[lc_lclist_1_listColumns[0].columnName] !== null ? row[lc_lclist_1_listColumns[0].columnName] : ('记录 ID: ' + row.id))) : ('记录 ID: ' + row.id) }}
                  </div>
                  <div class="card-fields" style="font-size: 13px; color: var(--el-text-color-regular); line-height: 1.8; margin-top: 10px;">
                    <div v-for="col in lc_lclist_1_listColumns.slice(1)" :key="col.columnName" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">{{ col.columnComment }}: </span>
                      <span>
                        <span v-if="lc_lclist_1_isOptionsField(col)">{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions[col.columnName], row[col.columnName]) }}</span>
                        <span v-else>{{ row[col.columnName] !== null ? row[col.columnName] : '-' }}</span>
                      </span>
                    </div>
                  </div>
                </div>
                <!-- 卡片的操作区 -->
                <div v-if="lc_lclist_1_hasOperation" class="card-actions" style="margin-top: 15px; padding-top: 10px; border-top: 1px dashed var(--el-border-color-light); display: flex; justify-content: flex-end; gap: 8px;">
                  <template v-for="btn in lc_lclist_1_normalizedRowButtons" :key="btn.type || btn">
                    <el-button 
                      link 
                      :type="lc_lclist_1_getButtonType(btn.type || btn)" 
                      :icon="lc_lclist_1_getButtonIcon(btn.type || btn)" 
                      :title="btn.label || lc_lclist_1_getDefaultLabel(btn.type || btn)" 
                      @click.stop="lc_lclist_1_handleRowAction(btn.type || btn, row)" 
                      v-if="lc_lclist_1_shouldShowRowButton(btn.type || btn, row)"
                    >
                      {{ btn.label || lc_lclist_1_getDefaultLabel(btn.type || btn) }}
                    </el-button>
                  </template>
                </div>
              </el-card>
            </el-col>
            <el-col v-if="lc_lclist_1_dataList.length === 0" :span="24">
              <el-empty description="暂无符合筛选条件的数据" />
            </el-col>
          </el-row>
        </div>

        <!-- 4. 底部分页 -->
        <pagination
          v-show="lc_lclist_1_prop_showPagination && lc_lclist_1_total > 0"
          :total="lc_lclist_1_total"
          v-model:page="lc_lclist_1_queryParams.pageNum"
          v-model:limit="lc_lclist_1_queryParams.pageSize"
          @pagination="lc_lclist_1_getList"
        />
      </div>
    </div>

    <!-- 5. 内置表单弹窗 -->
    <el-dialog
      v-if="lc_lclist_1_prop_formOpenType === 'dialog'"
      v-model="lc_lclist_1_formDialog.open"
      :title="lc_lclist_1_formDialog.title"
      width="80%"
      append-to-body
      destroy-on-close
      class="lc-form-dialog"
      @close="lc_lclist_1_getList"
    >
      <dynamic-renderer
        v-if="lc_lclist_1_formDialog.open"
        :path="lc_lclist_1_formDialog.path"
        :mode="lc_lclist_1_formDialog.mode"
        :id="lc_lclist_1_formDialog.id"
        :extra-data="lc_lclist_1_formDialog.extraData"
        @success="lc_lclist_1_handleFormSuccess"
      />
    </el-dialog>

    <!-- 导入弹窗 -->
    <el-dialog v-model="lc_lclist_1_importDialogVisible" title="数据导入" width="500px" append-to-body destroy-on-close>
      <div class="import-area" style="text-align: center; padding: 10px 0;">
        <el-button icon="Download" @click="lc_lclist_1_downloadTemplate" style="margin-bottom:15px">下载模板</el-button>
        <el-upload
          ref="lc_lclist_1_uploadRef"
          :action="lc_lclist_1_importUploadUrl"
          :auto-upload="false"
          :on-change="lc_lclist_1_handleImportFileChange"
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
        <el-button @click="lc_lclist_1_importDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="lc_lclist_1_handleImportSubmit" :loading="lc_lclist_1_importLoading">确认导入</el-button>
      </template>
    </el-dialog>

    <!-- 批量操作弹窗 -->
    <el-dialog v-model="lc_lclist_1_showBatchDialog" title="批量操作" width="500px" append-to-body destroy-on-close>
      <el-form :model="lc_lclist_1_batchForm" label-width="110px">
        <el-form-item label="选择字段">
          <el-select v-model="lc_lclist_1_batchForm.field" placeholder="请选择要批量修改的字段" style="width:100%" @change="lc_lclist_1_batchForm.value = ''">
            <el-option
              v-for="col in lc_lclist_1_batchFields"
              :key="col.columnName"
              :label="col.columnComment"
              :value="col.columnName"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="数据范围">
          <el-radio-group v-model="lc_lclist_1_batchForm.scope">
            <el-radio value="selected">所选数据 ({{ lc_lclist_1_selectedRows.length }}条)</el-radio>
            <el-radio value="all">全部数据 ({{ lc_lclist_1_total }}条)</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="设置值" v-if="lc_lclist_1_batchForm.field">
          <!-- 动态渲染该字段的输入组件 -->
          <el-select
            v-if="lc_lclist_1_isOptionsField(lc_lclist_1_getBatchFieldCol(lc_lclist_1_batchForm.field))"
            v-model="lc_lclist_1_batchForm.value"
            placeholder="请选择"
            style="width: 100%"
          >
            <el-option
              v-for="opt in lc_lclist_1_fieldOptions[lc_lclist_1_batchForm.field] || []"
              :key="opt.id !== undefined ? opt.id : opt.value"
              :label="opt.label || opt.name"
              :value="opt.id !== undefined ? opt.id : opt.value"
            />
          </el-select>
          <el-date-picker
            v-else-if="lc_lclist_1_getBatchFieldCol(lc_lclist_1_batchForm.field).componentType === 'date' || lc_lclist_1_getBatchFieldCol(lc_lclist_1_batchForm.field).componentType === 'date-picker'"
            v-model="lc_lclist_1_batchForm.value"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="选择日期"
            style="width: 100%"
          />
          <el-date-picker
            v-else-if="lc_lclist_1_getBatchFieldCol(lc_lclist_1_batchForm.field).componentType === 'datetime' || lc_lclist_1_getBatchFieldCol(lc_lclist_1_batchForm.field).componentType === 'datetime-picker'"
            v-model="lc_lclist_1_batchForm.value"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            placeholder="选择日期时间"
            style="width: 100%"
          />
          <el-input
            v-else
            v-model="lc_lclist_1_batchForm.value"
            placeholder="请输入新值"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="lc_lclist_1_showBatchDialog = false">取消</el-button>
        <el-button type="primary" @click="lc_lclist_1_handleBatchSubmit" :loading="lc_lclist_1_batchSubmitting">确认更新</el-button>
      </template>
    </el-dialog>

    <!-- 高级搜索抽屉 -->
    <el-drawer v-model="lc_lclist_1_showAdvancedQuery" title="高级搜索" size="450px" append-to-body>
      <el-form :model="lc_lclist_1_advancedParams" label-position="top" style="padding: 0 10px;">
        <el-form-item
          v-for="col in lc_lclist_1_advancedSearchFields"
          :key="col.columnName"
          :label="col.columnComment"
        >
          <!-- 级联选择 -->
          <el-cascader
            v-if="col.componentType === 'cascader'"
            v-model="lc_lclist_1_advancedParams[col.columnName]"
            :options="lc_lclist_1_fieldOptions[col.columnName] || []"
            :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }"
            :placeholder="'请选择' + col.columnComment"
            clearable
            style="width: 100%"
          />
          <!-- 下拉选择 -->
          <el-select
            v-else-if="lc_lclist_1_isOptionsField(col)"
            v-model="lc_lclist_1_advancedParams[col.columnName]"
            :placeholder="'请选择' + col.columnComment"
            clearable
            style="width: 100%"
          >
            <el-option
              v-for="opt in lc_lclist_1_fieldOptions[col.columnName] || []"
              :key="opt.id !== undefined ? opt.id : opt.value"
              :label="opt.label || opt.name"
              :value="opt.id !== undefined ? opt.id : opt.value"
            />
          </el-select>
          <!-- 日期范围选择 -->
          <el-date-picker
            v-else-if="col.componentType === 'date' || col.componentType === 'date-picker' || col.componentType === 'date-range'"
            v-model="lc_lclist_1_advancedParams[col.columnName + '_range']"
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
            v-model="lc_lclist_1_advancedParams[col.columnName + '_range']"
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
            v-model="lc_lclist_1_advancedParams[col.columnName + '_range']"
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
            v-model="lc_lclist_1_advancedParams[col.columnName]"
            placeholder="选择时间"
            style="width: 100%"
          />
          <!-- 默认普通文本 -->
          <el-input
            v-else
            v-model="lc_lclist_1_advancedParams[col.columnName]"
            :placeholder="'请输入' + col.columnComment"
            clearable
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item v-if="lc_lclist_1_hasAuditStatus" label="审核状态">
          <el-select v-model="lc_lclist_1_advancedParams.audit_status" placeholder="请选择审核状态" clearable style="width: 100%">
            <el-option label="待提交" value="0" />
            <el-option label="审核中" value="1" />
            <el-option label="已通过" value="2" />
            <el-option label="已驳回" value="3" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <div style="flex: auto">
          <el-button @click="lc_lclist_1_handleAdvancedReset">重置</el-button>
          <el-button type="primary" @click="lc_lclist_1_handleAdvancedQuery">查询</el-button>
        </div>
      </template>
    </el-drawer>
  </div>

<!-- /LC_BLOCK -->

【区块 报送数据列表区】
<!-- LC_BLOCK: right_content -->
    <div class="zone-right_content">
      <div ref="lcListRef" class="lc_lclist-wrapper lc_lclist_1-wrapper">
<!-- 解包自 lc-list 实例 1 -->
<!-- LC_BLOCK: lcListRef -->

<div class="lc-list-container" :class="`layout-${lc_lclist_1_prop_layoutMode}`">
    <div class="lc-list-layout">
      <!-- 0. 左侧分类/部门组织树 -->
        <div 
          v-if="lc_lclist_1_prop_showTree" 
          class="lc-tree-aside" 
          :class="{ 'is-collapsed': lc_lclist_1_isTreeCollapsed }"
        >
          <div class="tree-aside-header">
            <span class="tree-aside-title">{{ lc_lclist_1_prop_treeTitle }}</span>
          </div>
          <div class="tree-aside-body">
            <el-scrollbar>
              <el-tree
                ref="lc_lclist_1_treeRef"
                :data="lc_lclist_1_treeData"
                :props="lc_lclist_1_prop_treeProps"
                node-key="id"
                :indent="0"
                :expand-on-click-node="false"
                highlight-current
                default-expand-all
                @node-click="lc_lclist_1_handleTreeNodeClick"
                class="lc-tree-component"
              />
            </el-scrollbar>
          </div>
        </div>

      <!-- 左树收缩展开拉手 -->
      <div 
        v-if="lc_lclist_1_prop_showTree"
        class="tree-toggle-handle" 
        :class="{ 'is-collapsed': lc_lclist_1_isTreeCollapsed }"
        @click="lc_lclist_1_isTreeCollapsed = !lc_lclist_1_isTreeCollapsed"
      >
        <el-icon><component :is="lc_lclist_1_isTreeCollapsed ? 'ArrowRight' : 'ArrowLeft'" /></el-icon>
      </div>

      <!-- 右侧核心列表及表单展示 -->
      <div class="lc-list-main">
        <!-- 1. 顶部查询过滤面板 -->
        <el-form :model="lc_lclist_1_queryParams" ref="queryFormRef" :inline="true" v-if="lc_lclist_1_showSearch && lc_lclist_1_queryColumns.length > 0" class="query-form">
          <el-form-item
            v-for="col in lc_lclist_1_queryColumns.filter(col => col.columnName !== lc_lclist_1_prop_treeRelationField).slice(0, 3)"
            :key="col.columnName"
            :label="col.columnComment"
            :prop="col.columnName"
          >
            <!-- 级联选择条件搜索 -->
            <el-cascader
              v-if="col.componentType === 'cascader'"
              v-model="lc_lclist_1_queryParams[col.columnName]"
              :options="lc_lclist_1_fieldOptions[col.columnName] || []"
              :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }"
              :placeholder="'请选择' + col.columnComment"
              clearable
              style="width: 200px"
            />
            <!-- 下拉或备选项条件搜索 -->
            <el-select
              v-else-if="lc_lclist_1_isOptionsField(col)"
              v-model="lc_lclist_1_queryParams[col.columnName]"
              :placeholder="'请选择' + col.columnComment"
              clearable
              style="width: 200px"
            >
              <el-option
                v-for="opt in lc_lclist_1_fieldOptions[col.columnName] || []"
                :key="opt.id !== undefined ? opt.id : opt.value"
                :label="opt.label || opt.name"
                :value="opt.id !== undefined ? opt.id : opt.value"
              />
            </el-select>
            <!-- 日期条件选择 -->
            <el-date-picker
              v-else-if="col.componentType === 'date' || col.componentType === 'date-picker'"
              v-model="lc_lclist_1_queryParams[col.columnName]"
              type="date"
              value-format="YYYY-MM-DD"
              placeholder="选择日期"
              style="width: 200px"
            />
            <!-- 日期时间条件选择 -->
            <el-date-picker
              v-else-if="col.componentType === 'datetime' || col.componentType === 'datetime-picker'"
              v-model="lc_lclist_1_queryParams[col.columnName]"
              type="datetime"
              value-format="YYYY-MM-DD HH:mm:ss"
              placeholder="选择日期时间"
              style="width: 200px"
            />
            <!-- 时间条件选择 -->
            <el-time-picker
              v-else-if="col.componentType === 'time-picker'"
              v-model="lc_lclist_1_queryParams[col.columnName]"
              value-format="HH:mm:ss"
              placeholder="选择时间"
              style="width: 200px"
            />
            <!-- 固定时间点选择 -->
            <el-time-select
              v-else-if="col.componentType === 'time-select'"
              v-model="lc_lclist_1_queryParams[col.columnName]"
              placeholder="选择时间"
              style="width: 200px"
            />
            <!-- 默认普通文本搜索 -->
            <el-input
              v-else
              v-model="lc_lclist_1_queryParams[col.columnName]"
              :placeholder="'请输入' + col.columnComment"
              clearable
              style="width: 200px"
              @keyup.enter="lc_lclist_1_handleQuery"
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="Search" @click="lc_lclist_1_handleQuery">搜索</el-button>
            <el-button icon="Refresh" @click="lc_lclist_1_resetQuery">重置</el-button>
            <el-button type="info" plain icon="Search" @click="lc_lclist_1_showAdvancedQuery = true" v-if="lc_lclist_1_prop_showAdvanced && lc_lclist_1_queryColumns.length > 3">高级搜索</el-button>
          </el-form-item>
        </el-form>

        <!-- 2. 工具栏 -->
        <div v-if="lc_lclist_1_prop_showToolbar" class="table-toolbar">
          <div class="toolbar-left-actions">
            <slot name="toolbar" :selectedRows="lc_lclist_1_selectedRows">
              <el-button type="primary" icon="Plus" @click="lc_lclist_1_handleAdd" v-if="lc_lclist_1_canOperate && lc_lclist_1_getButtonTypes(lc_lclist_1_normalizedToolbarButtons).includes('add')">
                {{ lc_lclist_1_normalizedToolbarButtons.find(b => b.type === 'add')?.label || '新增' }}
              </el-button>
              <el-button type="success" plain icon="Edit" :disabled="lc_lclist_1_selectedRows.length !== 1" @click="lc_lclist_1_handleEdit(lc_lclist_1_selectedRows[0])" v-if="lc_lclist_1_canOperate && lc_lclist_1_getButtonTypes(lc_lclist_1_normalizedToolbarButtons).includes('edit')">
                {{ lc_lclist_1_normalizedToolbarButtons.find(b => b.type === 'edit')?.label || '修改' }}
              </el-button>
              <el-button type="primary" plain icon="DocumentCopy" :disabled="lc_lclist_1_selectedRows.length !== 1" @click="lc_lclist_1_handleToolbarCopy" v-if="lc_lclist_1_canOperate && lc_lclist_1_getButtonTypes(lc_lclist_1_normalizedToolbarButtons).includes('copy')">
                {{ lc_lclist_1_normalizedToolbarButtons.find(b => b.type === 'copy')?.label || '复制' }}
              </el-button>
              <el-button type="danger" icon="Delete" :disabled="lc_lclist_1_selectedRows.length === 0" @click="lc_lclist_1_handleBatchDelete" v-if="lc_lclist_1_canOperate && lc_lclist_1_getButtonTypes(lc_lclist_1_normalizedToolbarButtons).includes('batchDelete')">
                {{ lc_lclist_1_normalizedToolbarButtons.find(b => b.type === 'batchDelete')?.label || '批量删除' }}
              </el-button>
              <el-button type="success" plain icon="Promotion" :disabled="lc_lclist_1_selectedRows.length === 0" @click="lc_lclist_1_handleBatchSubmitReview" v-if="lc_lclist_1_canOperate && lc_lclist_1_hasAuditStatus && lc_lclist_1_getButtonTypes(lc_lclist_1_normalizedToolbarButtons).includes('batchSubmitReview')">
                {{ lc_lclist_1_normalizedToolbarButtons.find(b => b.type === 'batchSubmitReview')?.label || '批量提审' }}
              </el-button>
              <el-button type="warning" plain icon="Checked" :disabled="lc_lclist_1_selectedRows.length === 0" @click="lc_lclist_1_handleBatchAudit" v-if="lc_lclist_1_canOperate && lc_lclist_1_hasAuditStatus && lc_lclist_1_getButtonTypes(lc_lclist_1_normalizedToolbarButtons).includes('batchAudit')">
                {{ lc_lclist_1_normalizedToolbarButtons.find(b => b.type === 'batchAudit')?.label || '批量审核' }}
              </el-button>
              <el-button type="info" plain icon="Upload" @click="lc_lclist_1_handleImport" v-if="lc_lclist_1_canOperate && lc_lclist_1_getButtonTypes(lc_lclist_1_normalizedToolbarButtons).includes('import')">
                {{ lc_lclist_1_normalizedToolbarButtons.find(b => b.type === 'import')?.label || '导入' }}
              </el-button>
              <el-button type="warning" icon="Download" @click="lc_lclist_1_handleExport" v-if="lc_lclist_1_canOperate && lc_lclist_1_getButtonTypes(lc_lclist_1_normalizedToolbarButtons).includes('export')">
                {{ lc_lclist_1_normalizedToolbarButtons.find(b => b.type === 'export')?.label || '导出' }}
              </el-button>
              <el-button type="primary" plain icon="Operation" @click="lc_lclist_1_showBatchDialog = true" v-if="lc_lclist_1_canOperate && lc_lclist_1_getButtonTypes(lc_lclist_1_normalizedToolbarButtons).includes('batchEdit')">
                {{ lc_lclist_1_normalizedToolbarButtons.find(b => b.type === 'batchEdit')?.label || '批量修改' }}
              </el-button>
            </slot>
          </div>
          <right-toolbar v-model:showSearch="lc_lclist_1_showSearch" @queryTable="lc_lclist_1_getList" />
        </div>

        <!-- 3. 核心数据呈现区 -->
        <div class="data-view-wrapper" v-loading="lc_lclist_1_loading">
          <!-- 卡片单列布局模式 -->
          <el-row :gutter="20" class="card-view-list">
            <el-col
              v-for="row in lc_lclist_1_dataList"
              :key="row.id"
              :xs="24"
              :sm="24"
              :md="24"
              :lg="24"
              style="margin-bottom: 20px;"
            >
              <el-card shadow="hover" class="lc-card-item" :class="{ 'card-selected': lc_lclist_1_isSelected(row) }">
                <div class="card-content-click-area" @click="lc_lclist_1_handleCardClick(row)" style="cursor: pointer;">
                  <div class="card-header-title" style="font-weight: bold; font-size: 15px; border-bottom: 1px solid var(--el-border-color-light); padding-bottom: 8px;">
                    {{ lc_lclist_1_listColumns.length > 0 ? (lc_lclist_1_isOptionsField(lc_lclist_1_listColumns[0]) ? lc_lclist_1_getLabel(lc_lclist_1_fieldOptions[lc_lclist_1_listColumns[0].columnName], row[lc_lclist_1_listColumns[0].columnName]) : (row[lc_lclist_1_listColumns[0].columnName] !== null ? row[lc_lclist_1_listColumns[0].columnName] : ('记录 ID: ' + row.id))) : ('记录 ID: ' + row.id) }}
                  </div>
                  <div class="card-fields" style="font-size: 13px; color: var(--el-text-color-regular); line-height: 1.8; margin-top: 10px;">
                    <div v-for="col in lc_lclist_1_listColumns.slice(1)" :key="col.columnName" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
                      <span style="font-weight: 500;">{{ col.columnComment }}: </span>
                      <span>
                        <span v-if="lc_lclist_1_isOptionsField(col)">{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions[col.columnName], row[col.columnName]) }}</span>
                        <span v-else>{{ row[col.columnName] !== null ? row[col.columnName] : '-' }}</span>
                      </span>
                    </div>
                  </div>
                </div>
                <!-- 卡片的操作区 -->
                <div v-if="lc_lclist_1_hasOperation" class="card-actions" style="margin-top: 15px; padding-top: 10px; border-top: 1px dashed var(--el-border-color-light); display: flex; justify-content: flex-end; gap: 8px;">
                  <template v-for="btn in lc_lclist_1_normalizedRowButtons" :key="btn.type || btn">
                    <el-button 
                      link 
                      :type="lc_lclist_1_getButtonType(btn.type || btn)" 
                      :icon="lc_lclist_1_getButtonIcon(btn.type || btn)" 
                      :title="btn.label || lc_lclist_1_getDefaultLabel(btn.type || btn)" 
                      @click.stop="lc_lclist_1_handleRowAction(btn.type || btn, row)" 
                      v-if="lc_lclist_1_shouldShowRowButton(btn.type || btn, row)"
                    >
                      {{ btn.label || lc_lclist_1_getDefaultLabel(btn.type || btn) }}
                    </el-button>
                  </template>
                </div>
              </el-card>
            </el-col>
            <el-col v-if="lc_lclist_1_dataList.length === 0" :span="24">
              <el-empty description="暂无符合筛选条件的数据" />
            </el-col>
          </el-row>
        </div>

        <!-- 4. 底部分页 -->
        <pagination
          v-show="lc_lclist_1_prop_showPagination && lc_lclist_1_total > 0"
          :total="lc_lclist_1_total"
          v-model:page="lc_lclist_1_queryParams.pageNum"
          v-model:limit="lc_lclist_1_queryParams.pageSize"
          @pagination="lc_lclist_1_getList"
        />
      </div>
    </div>

    <!-- 5. 内置表单弹窗 -->
    <el-dialog
      v-if="lc_lclist_1_prop_formOpenType === 'dialog'"
      v-model="lc_lclist_1_formDialog.open"
      :title="lc_lclist_1_formDialog.title"
      width="80%"
      append-to-body
      destroy-on-close
      class="lc-form-dialog"
      @close="lc_lclist_1_getList"
    >
      <dynamic-renderer
        v-if="lc_lclist_1_formDialog.open"
        :path="lc_lclist_1_formDialog.path"
        :mode="lc_lclist_1_formDialog.mode"
        :id="lc_lclist_1_formDialog.id"
        :extra-data="lc_lclist_1_formDialog.extraData"
        @success="lc_lclist_1_handleFormSuccess"
      />
    </el-dialog>

    <!-- 导入弹窗 -->
    <el-dialog v-model="lc_lclist_1_importDialogVisible" title="数据导入" width="500px" append-to-body destroy-on-close>
      <div class="import-area" style="text-align: center; padding: 10px 0;">
        <el-button icon="Download" @click="lc_lclist_1_downloadTemplate" style="margin-bottom:15px">下载模板</el-button>
        <el-upload
          ref="lc_lclist_1_uploadRef"
          :action="lc_lclist_1_importUploadUrl"
          :auto-upload="false"
          :on-change="lc_lclist_1_handleImportFileChange"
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
        <el-button @click="lc_lclist_1_importDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="lc_lclist_1_handleImportSubmit" :loading="lc_lclist_1_importLoading">确认导入</el-button>
      </template>
    </el-dialog>

    <!-- 批量操作弹窗 -->
    <el-dialog v-model="lc_lclist_1_showBatchDialog" title="批量操作" width="500px" append-to-body destroy-on-close>
      <el-form :model="lc_lclist_1_batchForm" label-width="110px">
        <el-form-item label="选择字段">
          <el-select v-model="lc_lclist_1_batchForm.field" placeholder="请选择要批量修改的字段" style="width:100%" @change="lc_lclist_1_batchForm.value = ''">
            <el-option
              v-for="col in lc_lclist_1_batchFields"
              :key="col.columnName"
              :label="col.columnComment"
              :value="col.columnName"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="数据范围">
          <el-radio-group v-model="lc_lclist_1_batchForm.scope">
            <el-radio value="selected">所选数据 ({{ lc_lclist_1_selectedRows.length }}条)</el-radio>
            <el-radio value="all">全部数据 ({{ lc_lclist_1_total }}条)</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="设置值" v-if="lc_lclist_1_batchForm.field">
          <!-- 动态渲染该字段的输入组件 -->
          <el-select
            v-if="lc_lclist_1_isOptionsField(lc_lclist_1_getBatchFieldCol(lc_lclist_1_batchForm.field))"
            v-model="lc_lclist_1_batchForm.value"
            placeholder="请选择"
            style="width: 100%"
          >
            <el-option
              v-for="opt in lc_lclist_1_fieldOptions[lc_lclist_1_batchForm.field] || []"
              :key="opt.id !== undefined ? opt.id : opt.value"
              :label="opt.label || opt.name"
              :value="opt.id !== undefined ? opt.id : opt.value"
            />
          </el-select>
          <el-date-picker
            v-else-if="lc_lclist_1_getBatchFieldCol(lc_lclist_1_batchForm.field).componentType === 'date' || lc_lclist_1_getBatchFieldCol(lc_lclist_1_batchForm.field).componentType === 'date-picker'"
            v-model="lc_lclist_1_batchForm.value"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="选择日期"
            style="width: 100%"
          />
          <el-date-picker
            v-else-if="lc_lclist_1_getBatchFieldCol(lc_lclist_1_batchForm.field).componentType === 'datetime' || lc_lclist_1_getBatchFieldCol(lc_lclist_1_batchForm.field).componentType === 'datetime-picker'"
            v-model="lc_lclist_1_batchForm.value"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            placeholder="选择日期时间"
            style="width: 100%"
          />
          <el-input
            v-else
            v-model="lc_lclist_1_batchForm.value"
            placeholder="请输入新值"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="lc_lclist_1_showBatchDialog = false">取消</el-button>
        <el-button type="primary" @click="lc_lclist_1_handleBatchSubmit" :loading="lc_lclist_1_batchSubmitting">确认更新</el-button>
      </template>
    </el-dialog>

    <!-- 高级搜索抽屉 -->
    <el-drawer v-model="lc_lclist_1_showAdvancedQuery" title="高级搜索" size="450px" append-to-body>
      <el-form :model="lc_lclist_1_advancedParams" label-position="top" style="padding: 0 10px;">
        <el-form-item
          v-for="col in lc_lclist_1_advancedSearchFields"
          :key="col.columnName"
          :label="col.columnComment"
        >
          <!-- 级联选择 -->
          <el-cascader
            v-if="col.componentType === 'cascader'"
            v-model="lc_lclist_1_advancedParams[col.columnName]"
            :options="lc_lclist_1_fieldOptions[col.columnName] || []"
            :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }"
            :placeholder="'请选择' + col.columnComment"
            clearable
            style="width: 100%"
          />
          <!-- 下拉选择 -->
          <el-select
            v-else-if="lc_lclist_1_isOptionsField(col)"
            v-model="lc_lclist_1_advancedParams[col.columnName]"
            :placeholder="'请选择' + col.columnComment"
            clearable
            style="width: 100%"
          >
            <el-option
              v-for="opt in lc_lclist_1_fieldOptions[col.columnName] || []"
              :key="opt.id !== undefined ? opt.id : opt.value"
              :label="opt.label || opt.name"
              :value="opt.id !== undefined ? opt.id : opt.value"
            />
          </el-select>
          <!-- 日期范围选择 -->
          <el-date-picker
            v-else-if="col.componentType === 'date' || col.componentType === 'date-picker' || col.componentType === 'date-range'"
            v-model="lc_lclist_1_advancedParams[col.columnName + '_range']"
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
            v-model="lc_lclist_1_advancedParams[col.columnName + '_range']"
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
            v-model="lc_lclist_1_advancedParams[col.columnName + '_range']"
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
            v-model="lc_lclist_1_advancedParams[col.columnName]"
            placeholder="选择时间"
            style="width: 100%"
          />
          <!-- 默认普通文本 -->
          <el-input
            v-else
            v-model="lc_lclist_1_advancedParams[col.columnName]"
            :placeholder="'请输入' + col.columnComment"
            clearable
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item v-if="lc_lclist_1_hasAuditStatus" label="审核状态">
          <el-select v-model="lc_lclist_1_advancedParams.audit_status" placeholder="请选择审核状态" clearable style="width: 100%">
            <el-option label="待提交" value="0" />
            <el-option label="审核中" value="1" />
            <el-option label="已通过" value="2" />
            <el-option label="已驳回" value="3" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <div style="flex: auto">
          <el-button @click="lc_lclist_1_handleAdvancedReset">重置</el-button>
          <el-button type="primary" @click="lc_lclist_1_handleAdvancedQuery">查询</el-button>
        </div>
      </template>
    </el-drawer>
  </div>

<!-- /LC_BLOCK -->
</div>
    </div>
    <!-- /LC_BLOCK -->

