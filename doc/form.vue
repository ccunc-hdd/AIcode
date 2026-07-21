<template>

  <div class="report-portal-page">
      <!-- 业务区域：左侧导航树区域 -->
      <!-- NATIVE_BLOCK: left_nav -->
      <div class="zone-left_nav">
        <div class="nav-tree-header">
          <h3>报送导航</h3>
        </div>
        <el-tree
          ref="navTreeRef"
          :data="navTreeData"
          :props="navTreeProps"
          node-key="id"
          highlight-current
          default-expand-all
          @node-click="handleNavTreeNodeClick"
          class="custom-nav-tree"
        >
          <template #default="{ node, data }">
            <div v-if="data.type === 'year'" class="tree-year-node">
              <span class="year-label">{{ (data.label == null || data.label === 'null') ? '--' : data.label }}</span>
            </div>
            <div v-else class="tree-type-card">
              <div class="type-card-left">
                <span class="type-name">{{ (data.label == null || data.label === 'null') ? '--' : data.label }}</span>
              </div>
              <div class="type-card-right">
                <el-tag
                  :type="getStatusTagType(data.status)"
                  size="small"
                  class="status-tag"
                >
                  {{ (data.status != null && data.status !== 'null') ? data.status : '未开始' }}
                </el-tag>
              </div>
            </div>
          </template>
        </el-tree>
      </div>
      <!-- /NATIVE_BLOCK -->
  
      <!-- 业务区域：右侧主内容区域 -->
      <!-- BLOCK: right_main -->
      <div class="zone-right_main">
        <!-- 业务区域：查询条件与操作按钮区 -->
        <!-- NATIVE_BLOCK: right_query -->
        <div class="zone-right_query">
  
        </div>
        <!-- /NATIVE_BLOCK -->
  
        <!-- 业务区域：数据分页列表区 -->
        <!-- LC_BLOCK: right_list -->
        <div class="zone-right_list">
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
  
          <!-- 3. 核心数据呈现区：统一 el-card，不再使用 el-table（便于页面优化识别循环体操作区） -->
          <div class="data-view-wrapper" v-loading="lc_lclist_1_loading">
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
                  <div v-if="lc_lclist_1_canOperate && lc_lclist_1_shouldShowRowButton('edit', row)" class="card-top-right-edit">
                    <el-button
                      type="primary"
                      plain
                      size="small"
                      icon="Edit"
                      @click.stop="lc_lclist_1_handleEdit(row)"
                    >修改</el-button>
                  </div>
                  <div class="card-content-click-area" @click="lc_lclist_1_handleCardClick(row)" @dblclick.stop="lc_lclist_1_canOperate && lc_lclist_1_shouldShowRowButton('edit', row) && lc_lclist_1_handleEdit(row)">
                    <div class="card-header-title">
                      {{ lc_lclist_1_listColumns.length > 0 ? (lc_lclist_1_isOptionsField(lc_lclist_1_listColumns[0]) ? lc_lclist_1_getLabel(lc_lclist_1_fieldOptions[lc_lclist_1_listColumns[0].columnName], row[lc_lclist_1_listColumns[0].columnName]) : (row[lc_lclist_1_listColumns[0].columnName] !== null ? row[lc_lclist_1_listColumns[0].columnName] : ('记录 ID: ' + row.id))) : ('记录 ID: ' + row.id) }}
                    </div>
                    <div class="card-fields">
                      <div v-for="col in lc_lclist_1_listColumns.slice(1, 5)" :key="col.columnName" class="card-field-line">
                        <span class="card-field-label">{{ col.columnComment }}: </span>
                        <span class="card-field-value">
                          <span v-if="lc_lclist_1_isOptionsField(col)">{{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions[col.columnName], row[col.columnName]) }}</span>
                          <span v-else>{{ row[col.columnName] !== null ? row[col.columnName] : '-' }}</span>
                        </span>
                      </div>
                    </div>
                  </div>
                  <!-- 行操作固定落在卡片底部 .card-actions -->
                  <div v-if="lc_lclist_1_hasCardActions" class="card-actions">
                    <slot name="operation" :row="row">
                      <el-button
                        v-if="lc_lclist_1_canOperate && lc_lclist_1_shouldShowRowButton('edit', row)"
                        type="primary"
                        plain
                        size="small"
                        icon="Edit"
                        @click.stop="lc_lclist_1_handleEdit(row)"
                      >
                        修改
                      </el-button>
                      <template v-for="btn in lc_lclist_1_normalizedRowButtons" :key="btn.type || btn">
                        <el-button
                          v-if="(btn.type || btn) !== 'edit' && lc_lclist_1_shouldShowRowButton(btn.type || btn, row)"
                          link
                          :type="lc_lclist_1_getButtonType(btn.type || btn)"
                          :icon="lc_lclist_1_getButtonIcon(btn.type || btn)"
                          :title="btn.label || lc_lclist_1_getDefaultLabel(btn.type || btn)"
                          @click.stop="lc_lclist_1_handleRowAction(btn.type || btn, row)"
                        >
                          {{ btn.label || lc_lclist_1_getDefaultLabel(btn.type || btn) }}
                        </el-button>
                      </template>
                    </slot>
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
      </div>
      <!-- /BLOCK -->
    </div>
  
  </template>
  
  <script setup>
  import request, { download } from '@/utils/request';
  import useMetadataStore from '@/store/modules/metadata';
  import DynamicRenderer from '@/components/lowCode/DynamicRenderer.vue';
  import * as ElementPlusIconsVue from '@element-plus/icons-vue';
  import { ref, onMounted, computed, reactive, watch, useSlots, unref } from 'vue';
  import { getLcData } from '@/api/lc/dataService';
  import { ElMessage, ElMessageBox } from 'element-plus';
  import { useRouter } from 'vue-router';
  import { listBusinessColumnSimple } from '@/api/lowCode/model';
  import { getCustomDetailPage } from '@/api/lowCode/dynamicPage';
  const router = useRouter();
  const defaultQueryParams = ref({});
  const lc_lclist_1_prop_tableName = ref("lc_jcxxtbjd")
  const lc_lclist_1_prop_serviceCode = ref('')
  const lc_lclist_1_prop_formPath = ref('')
  const lc_lclist_1_prop_formOpenType = ref('dialog')
  const lc_lclist_1_prop_showTree = ref(false)
  const lc_lclist_1_prop_treeTableName = ref('')
  const lc_lclist_1_prop_treeRelationField = ref('categoryId')
  const lc_lclist_1_prop_treeProps = ref((() => ({
    label: 'label',
    children: 'children',
    value: 'id'
  }))())
  const lc_lclist_1_prop_treeTitle = ref('组织与分类架构')
  const lc_lclist_1_prop_customColumns = ref((() => null)())
  const lc_lclist_1_prop_customQueryColumns = ref((() => null)())
  const lc_lclist_1_prop_labelsMap = ref((() => ({}))())
  const lc_lclist_1_prop_viewType = ref("card")
  const lc_lclist_1_prop_showOperations = ref(false)
  const lc_lclist_1_prop_defaultQueryParams = computed(() => __unpackNormalizeProp("defaultQueryParams", defaultQueryParams))
  const lc_lclist_1_prop_toolbarButtons = computed(() => __unpackNormalizeProp("toolbarButtons", []))
  const lc_lclist_1_prop_showAdvanced = ref(true)
  const lc_lclist_1_prop_rowButtons = computed(() => __unpackNormalizeProp("rowButtons", []))
  const lc_lclist_1_prop_showSearch = computed(() => __unpackNormalizeProp("showSearch", true))
  const lc_lclist_1_prop_showToolbar = computed(() => __unpackNormalizeProp("showToolbar", false))
  const lc_lclist_1_prop_showPagination = ref(true)
  const lc_lclist_1_prop_pageSize = ref(10)
  const lc_lclist_1_prop_layoutMode = ref('standard')
  const lc_lclist_1_prop_extraFormData = ref((() => ({}))())
  const lc_lclist_1_queryColumns = ref([]);
  const lc_lclist_1_listColumns = ref([]);
  const lc_lclist_1_getDefaultLabel = type => {
    const labels = {
      'view': '查看',
      'edit': '编辑',
      'delete': '删除',
      'submit': '提审',
      'audit': '审核'
    };
    return labels[type] || type;
  };
  const lc_lclist_1_getDefaultToolLabel = type => {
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
    };
    return labels[type] || type;
  };
  
  
  function __unpackNormalizeProp(propName, val) {
    const v = unref(val);
    if (v == null || v === '') return v;
    if (propName === 'id') {
      if (typeof v === 'object') return v.id ?? v.recordId ?? '';
      return v;
    }
    if (propName === 'mode') {
      if (typeof v === 'object') return String(v.mode ?? v.value ?? 'add');
      return String(v);
    }
    return v;
  }
  
  const lcListRef = ref(null);
  const navTreeRef = ref(null);
  const navTreeData = ref([]);
  const navTreeProps = {
    label: 'label',
    children: 'children'
  };
  const INFOTYPE_LIST = ['基础信息报送', '年度改造计划报送', '一季度信息报送', '二季度信息报送', '三季度信息报送', '四季度信息报送', '年度验收信息报送'];
  const MODULE_BUTTONS_MAP = {
    '基础信息报送': [{
      label: '机构基础信息',
      tabKey: 'module_jcjcsj'
    }, {
      label: '系统基础信息',
      tabKey: 'module_xtjcsj'
    }, {
      label: '资源基础信息',
      tabKey: 'module_zyjcsj'
    }],
    '年度改造计划报送': [{
      label: '投入计划',
      tabKey: 'module_trjh'
    }, {
      label: '资源采购计划',
      tabKey: 'module_zycgjh'
    }, {
      label: '系统改造计划',
      tabKey: 'module_xtgjjh'
    }, {
      label: '其它任务计划',
      tabKey: 'module_qtrwjh'
    }],
    '一季度信息报送': [{
      label: '总体进展',
      tabKey: 'module_ztjz'
    }, {
      label: '存量替代情况',
      tabKey: 'module_cltdqk'
    }, {
      label: '系统替代情况',
      tabKey: 'module_xttdqk'
    }, {
      label: '产品使用问题台账',
      tabKey: 'module_cpsywttz'
    }, {
      label: '开源技术使用情况',
      tabKey: 'module_kyjssyqk'
    }],
    '二季度信息报送': [{
      label: '总体进展',
      tabKey: 'module_ztjz'
    }, {
      label: '存量替代情况',
      tabKey: 'module_cltdqk'
    }, {
      label: '系统替代情况',
      tabKey: 'module_xttdqk'
    }, {
      label: '产品使用问题台账',
      tabKey: 'module_cpsywttz'
    }, {
      label: '开源技术使用情况',
      tabKey: 'module_kyjssyqk'
    }],
    '三季度信息报送': [{
      label: '总体进展',
      tabKey: 'module_ztjz'
    }, {
      label: '存量替代情况',
      tabKey: 'module_cltdqk'
    }, {
      label: '系统替代情况',
      tabKey: 'module_xttdqk'
    }, {
      label: '产品使用问题台账',
      tabKey: 'module_cpsywttz'
    }, {
      label: '开源技术使用情况',
      tabKey: 'module_kyjssyqk'
    }],
    '四季度信息报送': [{
      label: '总体进展',
      tabKey: 'module_ztjz'
    }, {
      label: '存量替代情况',
      tabKey: 'module_cltdqk'
    }, {
      label: '系统替代情况',
      tabKey: 'module_xttdqk'
    }, {
      label: '产品使用问题台账',
      tabKey: 'module_cpsywttz'
    }, {
      label: '开源技术使用情况',
      tabKey: 'module_kyjssyqk'
    }],
    '年度验收信息报送': [{
      label: '信创工作完成情况',
      tabKey: 'module_xcgzwcqk'
    }, {
      label: '设备采购比例完成情况',
      tabKey: 'module_sbcgblwcqk'
    }, {
      label: '年度任务指标完成情况',
      tabKey: 'module_ndrwzbwcqk'
    }, {
      label: '实施方案改造任务未完成情况',
      tabKey: 'module_ssfagzrwwcqk'
    }, {
      label: '上线情况',
      tabKey: 'module_sxqk'
    }, {
      label: '采购中标情况',
      tabKey: 'module_cgzbqk'
    }, {
      label: '信创替代路线情况',
      tabKey: 'module_xctdlxqk'
    }, {
      label: '信创经验分享情况',
      tabKey: 'module_xcjyfxqk'
    }, {
      label: '信创审计情况',
      tabKey: 'module_xcsjqk'
    }, {
      label: '开源治理落实情况',
      tabKey: 'module_kyzllsqk'
    }, {
      label: '信创整体推进相关数据情况（产品）',
      tabKey: 'module_xczttjsjqk_cp'
    }, {
      label: '信创整体推进相关数据情况（系统）',
      tabKey: 'module_xczttjsjqk_xt'
    }, {
      label: '建设完成情况',
      tabKey: 'module_jswcqk'
    }, {
      label: '系统使用情况',
      tabKey: 'module_xtsyqk'
    }, {
      label: '文档资料情况',
      tabKey: 'module_wdzlqk'
    }]
  };
  const getModuleButtons = infotype => {
    return MODULE_BUTTONS_MAP[infotype] || [];
  };
  const getStatusTagType = status => {
    if (status === '已完成') return 'success';
    if (status === '进行中') return 'warning';
    return 'info';
  };
  const getAuditStatusTagType = auditStatus => {
    if (auditStatus === '2') return 'success';
    if (auditStatus === '0' || auditStatus === '1') return 'warning';
    if (auditStatus === '3') return 'danger';
    return 'info';
  };
  const getAuditStatusText = auditStatus => {
    const map = {
      '0': '待提交',
      '1': '待审核',
      '2': '已完成',
      '3': '审核拒绝'
    };
    return map[auditStatus] || '未开始';
  };
  const goToWorkbench = row => {
    if (!row || !row.id) return;
    const link = `/dynamic/323310373891608576/jgbsgzt_4856_0?id=${row.id}`;
    window.open(link, '_blank');
  };
  const handleDeleteRow = async row => {
    if (!row || !row.id) return;
    try {
      await ElMessageBox.confirm('确认删除该报送记录及所有关联子模块数据？', '删除确认', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      });
      const res = await request({
        url: `/lowCode/data/lc_jcxxtbjd/${row.id}`,
        method: 'delete'
      });
      if (res.code === 200) {
        ElMessage.success('删除成功');
        if (lcListRef.value && lcListRef.value.refresh) {
          lcListRef.value.refresh();
        }
      } else {
        ElMessage.error(res.msg || '删除失败');
      }
    } catch (err) {
      if (err !== 'cancel' && err !== 'close') {
        ElMessage.error('删除失败');
      }
    }
  };
  const handleNavTreeNodeClick = data => {
    if (!data) return;
    if (data.type === 'year') {
      if (data.year == null || data.year === 'null') {
        defaultQueryParams.value = {};
      } else {
        defaultQueryParams.value = {
          reportyear: data.year
        };
      }
    } else if (data.type === 'infotype') {
      const params = {};
      if (data.year != null && data.year !== 'null') {
        params.reportyear = data.year;
      }
      if (data.infotype != null && data.infotype !== 'null') {
        params.infotype = data.infotype;
      }
      defaultQueryParams.value = params;
    }
  };
  const buildNavTree = statusList => {
    const yearMap = {};
    statusList.forEach(item => {
      const year = item.reportyear;
      if (!yearMap[year]) {
        yearMap[year] = [];
      }
      yearMap[year].push({
        infotype: item.infotype,
        status: item.status
      });
    });
    const tree = [];
    Object.keys(yearMap).sort((a, b) => b.localeCompare(a)).forEach(year => {
      const yearNode = {
        id: `year_${year}`,
        label: `${year}年`,
        type: 'year',
        year: year,
        children: []
      };
      INFOTYPE_LIST.forEach(typeName => {
        const found = yearMap[year].find(t => t.infotype === typeName);
        const status = found ? found.status : '未开始';
        yearNode.children.push({
          id: `type_${year}_${typeName}`,
          label: typeName,
          type: 'infotype',
          year: year,
          infotype: typeName,
          status: status
        });
      });
      tree.push(yearNode);
    });
    const filterTree = (nodes) => {
      return nodes.filter(node => {
        if (node.label === null || node.label === 'null') return false;
        if (node.children && node.children.length) {
          node.children = filterTree(node.children);
        }
        return true;
      });
    };
    const filteredTree = filterTree(tree);
    return filteredTree;
  };
  onMounted(async () => {
    try {
      const res = await getLcData('api_native_nav_status');
      if (res.code === 200 && res.data) {
        const statusList = Array.isArray(res.data) ? res.data : [];
        navTreeData.value = buildNavTree(statusList);
      }
    } catch (err) {
      console.error('加载导航树状态失败', err);
    }
  });
  
  // --- 解包自 lc-button 实例 1 ---
  const lc_lcbutton_1_prop_name = ref("新增")
  const lc_lcbutton_1_prop_link = computed(() => __unpackNormalizeProp("link", `/dynamic/323310373891608576/jgbsgzt_4856_0?mode=add`))
  const lc_lcbutton_1_prop_type = ref("primary")
  const lc_lcbutton_1_prop_icon = ref("Plus")
  const lc_lcbutton_1_prop_plain = ref(false)
  const lc_lcbutton_1_prop_round = ref(false)
  const lc_lcbutton_1_prop_circle = ref(false)
  const lc_lcbutton_1_prop_size = ref('')
  const lc_lcbutton_1_prop_disabled = ref(false)
  const lc_lcbutton_1_prop_loading = ref(false)
  const lc_lcbutton_1_prop_autofocus = ref(false)
  const lc_lcbutton_1_prop_nativeType = ref('button')
  const lc_lcbutton_1_router = useRouter();
  const lc_lcbutton_1_iconComponent = computed(() => {
    if (!lc_lcbutton_1_prop_icon.value) return undefined;
    const iconName = lc_lcbutton_1_prop_icon.value.replace(/-(\w)/g, (match, letter) => letter.toUpperCase());
    return ElementPlusIconsVue[iconName] || ElementPlusIconsVue[lc_lcbutton_1_prop_icon.value];
  });
  const lc_lcbutton_1_getRoutePath = path => {
    const appId = sessionStorage.getItem('App-Id');
    return appId ? `/app/${appId}${path}` : path;
  };
  const lc_lcbutton_1_handleClick = event => {
    if (lc_lcbutton_1_prop_link.value) {
      const isExternal = /^(https?:)?\/\//.test(lc_lcbutton_1_prop_link.value);
      if (isExternal) {
        window.open(lc_lcbutton_1_prop_link.value, '_blank');
      } else {
        lc_lcbutton_1_router.push(lc_lcbutton_1_getRoutePath(lc_lcbutton_1_prop_link.value));
      }
    } else {
      /* TODO[unpack]: 原事件 emit('click', event)，请在宿主页面接入 */undefined;
    }
  };
  
  // --- 解包自 lc-button 实例 2 ---
  const lc_lcbutton_2_prop_name = ref("修改")
  const lc_lcbutton_2_prop_link = computed(() => __unpackNormalizeProp("link", `/dynamic/323310373891608576/jgbsgzt_4856_0`))
  const lc_lcbutton_2_prop_type = ref("warning")
  const lc_lcbutton_2_prop_icon = ref("Edit")
  const lc_lcbutton_2_prop_plain = ref("")
  const lc_lcbutton_2_prop_round = ref(false)
  const lc_lcbutton_2_prop_circle = ref(false)
  const lc_lcbutton_2_prop_size = ref('')
  const lc_lcbutton_2_prop_disabled = computed(() => __unpackNormalizeProp("disabled", true))
  const lc_lcbutton_2_prop_loading = ref(false)
  const lc_lcbutton_2_prop_autofocus = ref(false)
  const lc_lcbutton_2_prop_nativeType = ref('button')
  const lc_lcbutton_2_router = useRouter();
  const lc_lcbutton_2_iconComponent = computed(() => {
    if (!lc_lcbutton_2_prop_icon.value) return undefined;
    const iconName = lc_lcbutton_2_prop_icon.value.replace(/-(\w)/g, (match, letter) => letter.toUpperCase());
    return ElementPlusIconsVue[iconName] || ElementPlusIconsVue[lc_lcbutton_2_prop_icon.value];
  });
  const lc_lcbutton_2_getRoutePath = path => {
    const appId = sessionStorage.getItem('App-Id');
    return appId ? `/app/${appId}${path}` : path;
  };
  const lc_lcbutton_2_handleClick = event => {
    if (lc_lcbutton_2_prop_link.value) {
      const isExternal = /^(https?:)?\/\//.test(lc_lcbutton_2_prop_link.value);
      if (isExternal) {
        window.open(lc_lcbutton_2_prop_link.value, '_blank');
      } else {
        lc_lcbutton_2_router.push(lc_lcbutton_2_getRoutePath(lc_lcbutton_2_prop_link.value));
      }
    } else {
      /* TODO[unpack]: 原事件 emit('click', event)，请在宿主页面接入 */undefined;
    }
  };
  
  // --- 解包自 lc-button 实例 3 ---
  const lc_lcbutton_3_prop_name = ref("删除")
  const lc_lcbutton_3_prop_link = computed(() => __unpackNormalizeProp("link", ''))
  const lc_lcbutton_3_prop_type = ref("danger")
  const lc_lcbutton_3_prop_icon = ref("Delete")
  const lc_lcbutton_3_prop_plain = ref("")
  const lc_lcbutton_3_prop_round = ref(false)
  const lc_lcbutton_3_prop_circle = ref(false)
  const lc_lcbutton_3_prop_size = ref('')
  const lc_lcbutton_3_prop_disabled = computed(() => __unpackNormalizeProp("disabled", true))
  const lc_lcbutton_3_prop_loading = ref(false)
  const lc_lcbutton_3_prop_autofocus = ref(false)
  const lc_lcbutton_3_prop_nativeType = ref('button')
  const lc_lcbutton_3_router = useRouter();
  const lc_lcbutton_3_iconComponent = computed(() => {
    if (!lc_lcbutton_3_prop_icon.value) return undefined;
    const iconName = lc_lcbutton_3_prop_icon.value.replace(/-(\w)/g, (match, letter) => letter.toUpperCase());
    return ElementPlusIconsVue[iconName] || ElementPlusIconsVue[lc_lcbutton_3_prop_icon.value];
  });
  const lc_lcbutton_3_getRoutePath = path => {
    const appId = sessionStorage.getItem('App-Id');
    return appId ? `/app/${appId}${path}` : path;
  };
  const lc_lcbutton_3_handleClick = event => {
    if (lc_lcbutton_3_prop_link.value) {
      const isExternal = /^(https?:)?\/\//.test(lc_lcbutton_3_prop_link.value);
      if (isExternal) {
        window.open(lc_lcbutton_3_prop_link.value, '_blank');
      } else {
        lc_lcbutton_3_router.push(lc_lcbutton_3_getRoutePath(lc_lcbutton_3_prop_link.value));
      }
    } else {
      /* TODO[unpack]: 原事件 emit('click', event)，请在宿主页面接入 */undefined;
    }
  };
  
  // --- 解包自 lc-button 实例 4 ---
  const lc_lcbutton_4_prop_name = ref("复制")
  const lc_lcbutton_4_prop_link = computed(() => __unpackNormalizeProp("link", ''))
  const lc_lcbutton_4_prop_type = ref("info")
  const lc_lcbutton_4_prop_icon = ref("CopyDocument")
  const lc_lcbutton_4_prop_plain = ref("")
  const lc_lcbutton_4_prop_round = ref(false)
  const lc_lcbutton_4_prop_circle = ref(false)
  const lc_lcbutton_4_prop_size = ref('')
  const lc_lcbutton_4_prop_disabled = computed(() => __unpackNormalizeProp("disabled", true))
  const lc_lcbutton_4_prop_loading = ref(false)
  const lc_lcbutton_4_prop_autofocus = ref(false)
  const lc_lcbutton_4_prop_nativeType = ref('button')
  const lc_lcbutton_4_router = useRouter();
  const lc_lcbutton_4_iconComponent = computed(() => {
    if (!lc_lcbutton_4_prop_icon.value) return undefined;
    const iconName = lc_lcbutton_4_prop_icon.value.replace(/-(\w)/g, (match, letter) => letter.toUpperCase());
    return ElementPlusIconsVue[iconName] || ElementPlusIconsVue[lc_lcbutton_4_prop_icon.value];
  });
  const lc_lcbutton_4_getRoutePath = path => {
    const appId = sessionStorage.getItem('App-Id');
    return appId ? `/app/${appId}${path}` : path;
  };
  const lc_lcbutton_4_handleClick = event => {
    if (lc_lcbutton_4_prop_link.value) {
      const isExternal = /^(https?:)?\/\//.test(lc_lcbutton_4_prop_link.value);
      if (isExternal) {
        window.open(lc_lcbutton_4_prop_link.value, '_blank');
      } else {
        lc_lcbutton_4_router.push(lc_lcbutton_4_getRoutePath(lc_lcbutton_4_prop_link.value));
      }
    } else {
      /* TODO[unpack]: 原事件 emit('click', event)，请在宿主页面接入 */undefined;
    }
  };
  
  // --- 解包自 lc-list 实例 1 ---
  const lc_lclist_1_customDetailRoutePath = ref('');
  const lc_lclist_1_metadataStore = useMetadataStore();
  const lc_lclist_1_slots = useSlots();
  /** 卡片底部操作区：有插槽 / showOperations / 或配置了 rowButtons 时展示 */
  const lc_lclist_1_hasCardActions = computed(() => {
    if (lc_lclist_1_slots.operation) {
      return true;
    }
    if (lc_lclist_1_prop_showOperations.value) {
      return true;
    }
    const buttons = lc_lclist_1_prop_rowButtons.value;
    if (!buttons || !Array.isArray(buttons)) {
      return true;
    }
    return buttons.length > 0;
  });
  
  /**
   * 将数据类型映射为组件类型
   * @param {String} type - 数据类型 (String, number, Integer, Date, Boolean 等)
   * @returns {String} 对应的组件类型
   */
  const lc_lclist_1_mapTypeToComponent = type => {
    if (!type) return 'input';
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
    };
    return typeMap[type] || 'input';
  };
  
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
   * @property {String} viewType 列表展示风格（兼容保留）。当前固定为卡片网格（el-card），不再渲染 el-table。
   * @property {Boolean} showOperations 是否显示右侧行级操作按钮（默认 true）。
   * @property {Object} defaultQueryParams 默认附带的后台查询过滤条件参数对象。
   *   支持比较运算符后缀（物理列名+后缀）：
   *   - col / col=值：等于（远程选择类）或模糊（文本类）
   *   - col_ne：不等于（<>）；值为数组时为 NOT IN
   *   - col_gt / col_gte：大于 / 大于等于
   *   - col_lt / col_lte：小于 / 小于等于
   *   - col_start / col_end：大于等于 / 小于等于（区间，与 gte/lte 等价）
   *   示例：{ status_ne: '0', score_gte: 60, create_time_end: '2026-12-31' }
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
  
  const lc_lclist_1_router = useRouter();
  const lc_lclist_1_loading = ref(false);
  const lc_lclist_1_showSearch = ref(lc_lclist_1_prop_showSearch.value);
  const lc_lclist_1_columns = ref([]);
  const lc_lclist_1_dataList = ref([]);
  const lc_lclist_1_total = ref(0);
  const lc_lclist_1_selectedRows = ref([]);
  
  // 左侧分类树相关状态
  const lc_lclist_1_isTreeCollapsed = ref(false);
  const lc_lclist_1_treeData = ref([]);
  const lc_lclist_1_treeRef = ref(null);
  
  // 搜索表单条件模型
  const lc_lclist_1_queryParams = reactive({
    pageNum: 1,
    pageSize: lc_lclist_1_prop_pageSize.value
  });
  
  // 内置表单弹窗的状态管理
  const lc_lclist_1_formDialog = reactive({
    open: false,
    title: '表单详情',
    path: '',
    mode: 'view',
    id: null,
    extraData: {}
  });
  
  // 导入相关状态
  const lc_lclist_1_importDialogVisible = ref(false);
  const lc_lclist_1_importLoading = ref(false);
  const lc_lclist_1_uploadRef = ref(null);
  const lc_lclist_1_importFile = ref(null);
  
  // 批量操作状态
  const lc_lclist_1_showBatchDialog = ref(false);
  const lc_lclist_1_batchSubmitting = ref(false);
  const lc_lclist_1_batchForm = reactive({
    field: '',
    scope: 'selected',
    value: ''
  });
  
  // 高级搜索状态
  const lc_lclist_1_showAdvancedQuery = ref(false);
  const lc_lclist_1_advancedParams = reactive({});
  
  // 审核状态判断
  const lc_lclist_1_hasAuditStatus = computed(() => {
    return lc_lclist_1_listColumns.value.some(col => col.columnName === 'audit_status') || lc_lclist_1_columns.value.some(col => col.columnName === 'audit_status');
  });
  
  // 可进行批量修改的字段
  const lc_lclist_1_batchFields = computed(() => {
    return lc_lclist_1_listColumns.value.filter(col => {
      return !['id', 'audit_status', 'createTime', 'updateTime', 'delFlag', 'userId', 'deptId', 'unitId'].includes(col.columnName) && !['image-upload', 'upload'].includes(col.componentType);
    });
  });
  const lc_lclist_1_getBatchFieldCol = fieldName => {
    return lc_lclist_1_batchFields.value.find(c => c.columnName === fieldName) || {};
  };
  
  // 可用于高级搜索的字段
  const lc_lclist_1_advancedSearchFields = computed(() => {
    return lc_lclist_1_queryColumns.value.filter(col => {
      return !['id', 'audit_status'].includes(col.columnName);
    });
  });
  
  // 筛选出可用于过滤条件 (isQuery === 1) 的字段
  // 筛选出可在列表 (isList === 1) 中呈现的字段
  // 各字段对应的备选项字典映射
  const lc_lclist_1_fieldOptions = reactive({});
  
  // 处理 rowButtons，支持字符串数组和对象数组两种格式
  const lc_lclist_1_normalizedRowButtons = computed(() => {
    if (!lc_lclist_1_prop_rowButtons.value) return ['view', 'edit', 'delete', 'submit', 'audit'];
    if (!Array.isArray(lc_lclist_1_prop_rowButtons.value)) return ['view', 'edit', 'delete', 'submit', 'audit'];
    return lc_lclist_1_prop_rowButtons.value.map(btn => {
      if (typeof btn === 'string') {
        return {
          type: btn,
          label: lc_lclist_1_getDefaultLabel(btn)
        };
      }
      return btn;
    });
  });
  
  // 处理 toolbarButtons，支持字符串数组和对象数组两种格式
  const lc_lclist_1_normalizedToolbarButtons = computed(() => {
    if (!lc_lclist_1_prop_toolbarButtons.value) return ['add', 'edit', 'copy', 'batchDelete', 'batchSubmitReview', 'batchAudit', 'import', 'export', 'batchEdit'];
    if (!Array.isArray(lc_lclist_1_prop_toolbarButtons.value)) return ['add', 'edit', 'copy', 'batchDelete', 'batchSubmitReview', 'batchAudit', 'import', 'export', 'batchEdit'];
    return lc_lclist_1_prop_toolbarButtons.value.map(btn => {
      if (typeof btn === 'string') {
        return {
          type: btn,
          label: lc_lclist_1_getDefaultToolLabel(btn)
        };
      }
      return btn;
    });
  });
  
  // 获取按钮默认标签
  // 获取按钮类型列表（用于兼容）
  const lc_lclist_1_getButtonTypes = normalizedButtons => {
    if (!Array.isArray(normalizedButtons)) return [];
    return normalizedButtons.map(btn => {
      if (typeof btn === 'object' && btn !== null) {
        return btn.type;
      }
      return btn;
    });
  };
  
  // 获取按钮类型对应的 Element Plus 类型
  const lc_lclist_1_getButtonType = type => {
    const typeMap = {
      'view': 'primary',
      'edit': 'primary',
      'delete': 'danger',
      'submit': 'success',
      'audit': 'warning'
    };
    return typeMap[type] || 'primary';
  };
  
  // 获取按钮图标
  const lc_lclist_1_getButtonIcon = type => {
    const iconMap = {
      'view': 'View',
      'edit': 'Edit',
      'delete': 'Delete',
      'submit': 'Promotion',
      'audit': 'Checked'
    };
    return iconMap[type] || 'View';
  };
  
  // 判断行按钮是否应该显示
  const lc_lclist_1_shouldShowRowButton = (type, row) => {
    if (type === 'view') return true;
    if (!lc_lclist_1_canOperate) return false;
    if (type === 'edit' || type === 'delete') {
      if (lc_lclist_1_hasAuditStatus.value && ['1', '2'].includes(row.audit_status)) {
        return false;
      }
      return true;
    }
    if (type === 'submit') {
      return lc_lclist_1_hasAuditStatus.value && (row.audit_status == '0' || !row.audit_status);
    }
    if (type === 'audit') {
      return lc_lclist_1_hasAuditStatus.value && row.audit_status == '1';
    }
    return true;
  };
  
  // 处理行按钮操作
  const lc_lclist_1_handleRowAction = (type, row) => {
    switch (type) {
      case 'view':
        lc_lclist_1_handleView(row);
        break;
      case 'edit':
        lc_lclist_1_handleEdit(row);
        break;
      case 'delete':
        lc_lclist_1_handleDelete(row);
        break;
      case 'submit':
        lc_lclist_1_handleSubmit(row);
        break;
      case 'audit':
        lc_lclist_1_handleAudit(row);
        break;
      default:
        // 自定义按钮可以通过事件监听
        /* TODO[unpack]: 原事件 emit('custom-action', {
          type,
          row
        })，请在宿主页面接入 */
        undefined;
    }
  };
  
  // 是否有增删改查对应实体的入口
  const lc_lclist_1_canOperate = computed(() => {
    return !!(lc_lclist_1_prop_tableName.value || lc_lclist_1_prop_formPath.value);
  });
  
  // 左树节点点击联动逻辑：分类树节点结构为 { id, label, children }，列表过滤必须传 id
  const lc_lclist_1_handleTreeNodeClick = (nodeData) => {
    if (!nodeData) return;
    const treeValKey = lc_lclist_1_prop_treeProps.value?.value;
    const selectedVal = (treeValKey && treeValKey !== 'label' && nodeData[treeValKey] != null)
      ? nodeData[treeValKey]
      : (nodeData.id ?? nodeData.value);
    lc_lclist_1_queryParams[lc_lclist_1_prop_treeRelationField.value] = selectedVal;
    lc_lclist_1_handleQuery();
  }
  
  // 获取左树分类数据（默认走 /system/categoryTree/tree，仅 sys_dept / api_* 例外）
  const lc_lclist_1_loadTreeData = async () => {
    if (!lc_lclist_1_prop_showTree.value) return;
    const lc_lclist_1_treeSource = lc_lclist_1_prop_treeTableName.value || lc_lclist_1_prop_tableName.value;
    if (!lc_lclist_1_treeSource) return;
    try {
      let url = '';
      let params = {};
      let method = 'get';
      if (lc_lclist_1_treeSource === 'sys_dept') {
        url = '/system/user/deptTree';
      } else if (lc_lclist_1_treeSource.startsWith('api_')) {
        url = `/api/lc/data-service/${lc_lclist_1_treeSource}`;
        method = 'post';
      } else {
        url = '/system/categoryTree/tree';
        params = { categoryType: `${lc_lclist_1_treeSource}_${lc_lclist_1_prop_treeRelationField.value}` };
      }
      const res = await request({
        url,
        method,
        params: method === 'get' ? params : undefined,
        data: method === 'post' ? params : undefined
      });
      if (res.code === 200) {
        let data = res.data || res.rows || [];
        lc_lclist_1_treeData.value = Array.isArray(data) ? data : [data];
      }
    } catch (e) {
      console.error('获取左侧分类树数据失败:', e);
    }
  };
  
  // 获取通用写/删接口的主物理表名
  const lc_lclist_1_getActionTableName = () => {
    if (lc_lclist_1_prop_tableName.value) return lc_lclist_1_prop_tableName.value;
    if (lc_lclist_1_prop_formPath.value) {
      // 试图从 /dynamic/lc_cgd/form 解析出物理表名 lc_cgd
      const match = lc_lclist_1_prop_formPath.value.match(/\/dynamic\/([a-zA-Z0-9_]+)/);
      if (match && match[1]) return match[1];
  
      // 如果形式就是表名，直接返回
      if (!lc_lclist_1_prop_formPath.value.includes('/')) return lc_lclist_1_prop_formPath.value;
    }
    return '';
  };
  
  // 自动补全应用级路由前缀 (低代码多租户应用支持)
  const lc_lclist_1_getRoutePath = path => {
    const appId = sessionStorage.getItem('App-Id');
    return appId ? `/app/${appId}${path}` : path;
  };
  
  // 解析并格式化表单路径
  const lc_lclist_1_resolveFormPath = (mode, row = {}) => {
    let path = lc_lclist_1_prop_formPath.value;
  
    // 1. 若 formPath 为空，优先使用自定义详情页路由；若都为空则使用默认的表单页
    if (!path) {
      if (lc_lclist_1_customDetailRoutePath.value) {
        path = lc_lclist_1_customDetailRoutePath.value;
      } else if (lc_lclist_1_prop_tableName.value) {
        path = `/dynamic/${lc_lclist_1_prop_tableName.value}/form`;
      }
    }
    if (!path) return '';
  
    // 2. 如果只是表名，自动包装为标准的低代码动态路由
    if (!path.includes('/')) {
      path = `/dynamic/${path}/form`;
    }
  
    // 3. 处理参数占位符替换
    let targetPath = path;
    if (targetPath.includes(':mode')) {
      targetPath = targetPath.replace(':mode', mode);
    }
    if (targetPath.includes(':id') && row.id) {
      targetPath = targetPath.replace(':id', row.id);
    }
  
    // 4. 若无问号，智能补全基础 Query
    if (!targetPath.includes('?')) {
      if (mode === 'add') {
        targetPath += `?mode=${mode}`;
      } else if (row.id) {
        targetPath += `?id=${row.id}&mode=${mode}`;
      }
    }
    return targetPath;
  };
  
  // 内置流程统一打开表单
  const lc_lclist_1_openForm = (mode, row = {}) => {
    /* TODO[unpack]: 原事件 emit(mode, row)，请在宿主页面接入 */undefined;
    const path = lc_lclist_1_resolveFormPath(mode, row);
    if (!path) return;
    if (lc_lclist_1_prop_formOpenType.value === 'dialog') {
      const rendererPath = path.split('?')[0];
      lc_lclist_1_formDialog.title = mode === 'add' ? '新增数据' : mode === 'edit' ? '修改数据' : mode === 'copy' ? '复制数据' : '数据详情';
      lc_lclist_1_formDialog.path = rendererPath;
      lc_lclist_1_formDialog.mode = mode;
      lc_lclist_1_formDialog.id = row.id || null;
      lc_lclist_1_formDialog.extraData = lc_lclist_1_prop_extraFormData.value || {};
      lc_lclist_1_formDialog.open = true;
    } else if (lc_lclist_1_prop_formOpenType.value === 'router') {
      lc_lclist_1_router.push(lc_lclist_1_getRoutePath(path));
    } else if (lc_lclist_1_prop_formOpenType.value === '_blank') {
      const resolved = lc_lclist_1_router.resolve(lc_lclist_1_getRoutePath(path));
      window.open(resolved.href, '_blank');
    }
  };
  
  // 弹窗提交成功后自动回调刷新
  const lc_lclist_1_handleFormSuccess = async recordId => {
    const ed = lc_lclist_1_formDialog.extraData || {};
    // 反向关联绑定：新增模式下，自动在中间表建立主表→子表关联
    if (lc_lclist_1_formDialog.mode === 'add' && recordId && ed._relateMainTable && ed._relateMainId && ed._relateFieldName) {
      try {
        await request({
          url: '/lowCode/data/relations/bind',
          method: 'post',
          data: {
            mainTable: ed._relateMainTable,
            mainId: ed._relateMainId,
            fieldName: ed._relateFieldName,
            relateTable: lc_lclist_1_prop_tableName.value,
            relateIds: [recordId]
          }
        });
      } catch (e) {
        console.error('绑定反向关联失败:', e);
      }
    }
    lc_lclist_1_formDialog.open = false;
  };
  
  // 判断是否是需要翻译的选项列
  const lc_lclist_1_isOptionsField = col => {
    if (!col || !col.componentType) return false;
    if (col.componentType.includes('date') || col.componentType.includes('time')) return false;
    return ['select', 'options', 'cascader', 'radio'].includes(col.componentType);
  };
  
  // 选项标签反查与逗号拼接
  const lc_lclist_1_getLabel = (options, value) => {
    if (!options || options.length === 0 || value === undefined || value === null || value === '') return value;
    let valArr = value;
    if (typeof value === 'string' && value.startsWith('[') && value.endsWith(']')) {
      try {
        valArr = JSON.parse(value);
      } catch (e) {
        valArr = value;
      }
    }
    const resolve = val => {
      const stack = [...options];
      while (stack.length > 0) {
        const node = stack.pop();
        if (String(node.id !== undefined ? node.id : node.value) === String(val)) return node.name || node.label;
        if (node.children && node.children.length > 0) stack.push(...node.children);
      }
      return val;
    };
    if (Array.isArray(valArr)) return valArr.map(v => resolve(v)).join(', ');
    return resolve(valArr);
  };
  
  // 图片预览路径转换
  const lc_lclist_1_getImgPreviewUrl = val => {
    if (!val) return '';
    const baseUrl = import.meta.env.VITE_APP_BASE_API || '';
    const firstFile = val.split(',')[0];
    return firstFile.startsWith('http') ? firstFile : window.location.origin + baseUrl + '/file/' + firstFile;
  };
  
  // 选项列数据初始化获取
  const lc_lclist_1_loadFieldOptions = async col => {
    if (col.options) {
      try {
        const parsed = JSON.parse(col.options);
        if (Array.isArray(parsed)) {
          lc_lclist_1_fieldOptions[col.columnName] = parsed;
          return;
        }
      } catch (e) {
        const opts = col.options.split(',').map(item => {
          const parts = item.split(':');
          return {
            id: parts[0],
            label: parts[1] || parts[0]
          };
        });
        lc_lclist_1_fieldOptions[col.columnName] = opts;
        return;
      }
    }
    const categoryTable = lc_lclist_1_getActionTableName() || 'dataService';
    try {
      const res = await request({
        url: '/system/categoryTree/tree',
        method: 'get',
        params: {
          categoryType: `${categoryTable}_${col.columnName}`
        }
      });
      if (res.code === 200 && res.data) {
        const rootChildren = res.data[0]?.children || res.data;
        lc_lclist_1_fieldOptions[col.columnName] = Array.isArray(rootChildren) ? rootChildren : [rootChildren];
      }
    } catch (e) {
      console.error(`列表加载字段 ${col.columnName} 下拉选项失败:`, e);
    }
  };
  
  // 加载模型列表列及查询列配置元数据
  const lc_lclist_1_loadMetadata = async () => {
    lc_lclist_1_loading.value = true;
    try {
      // 1. 若外部有手动配置列及查询参数，直接使用外部配置
      if (lc_lclist_1_prop_customColumns.value) {
        lc_lclist_1_listColumns.value = lc_lclist_1_prop_customColumns.value;
      }
      if (lc_lclist_1_prop_customQueryColumns.value) {
        lc_lclist_1_queryColumns.value = lc_lclist_1_prop_customQueryColumns.value;
      }
  
      // 2. 数据服务接口模式（若无手动配置，则通过数据服务配置元数据自适应）
      if (lc_lclist_1_prop_serviceCode.value && (!lc_lclist_1_prop_customColumns.value || !lc_lclist_1_prop_customQueryColumns.value)) {
        const res = await request({
          url: `/api/lc/data-service/${lc_lclist_1_prop_serviceCode.value}/config`,
          method: 'get'
        });
        if (res.code === 200 && res.data) {
          const config = res.data;
  
          // 解析请求参数绑定为查询项
          if (!lc_lclist_1_prop_customQueryColumns.value && config.reqParamsJson) {
            try {
              const reqFields = JSON.parse(config.reqParamsJson);
              if (Array.isArray(reqFields)) {
                lc_lclist_1_queryColumns.value = reqFields.map(item => ({
                  columnName: item.name,
                  columnComment: item.desc || item.name,
                  componentType: lc_lclist_1_mapTypeToComponent(item.type),
                  options: item.options
                }));
              }
            } catch (e) {
              console.error("解析请求参数定义 JSON 失败:", e);
            }
          }
  
          // 解析响应参数绑定为表格列
          if (!lc_lclist_1_prop_customColumns.value && config.resParamsJson) {
            try {
              const resFields = JSON.parse(config.resParamsJson);
              if (Array.isArray(resFields)) {
                lc_lclist_1_listColumns.value = resFields.map(item => ({
                  columnName: item.name,
                  columnComment: item.desc || item.name,
                  componentType: lc_lclist_1_mapTypeToComponent(item.type),
                  options: item.options
                }));
              }
            } catch (e) {
              console.error("解析响应参数定义 JSON 失败:", e);
            }
          }
        }
      }
      // 3. 传统物理表模式元数据加载
      else if (lc_lclist_1_prop_tableName.value && !lc_lclist_1_prop_serviceCode.value) {
        const columnsData = await lc_lclist_1_metadataStore.getBusinessColumns(lc_lclist_1_prop_tableName.value);
        if (columnsData) {
          lc_lclist_1_columns.value = [...columnsData].sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0));
          if (!lc_lclist_1_prop_customQueryColumns.value) {
            lc_lclist_1_queryColumns.value = lc_lclist_1_columns.value.filter(col => col.isQuery === 1);
          }
          if (!lc_lclist_1_prop_customColumns.value) {
            lc_lclist_1_listColumns.value = lc_lclist_1_columns.value.filter(col => col.isList === 1);
          }
        }
      }
  
      // 提取查询列模型对象初值并绑定
      lc_lclist_1_queryColumns.value.forEach(col => {
        if (lc_lclist_1_queryParams[col.columnName] === undefined) {
          lc_lclist_1_queryParams[col.columnName] = '';
        }
      });
  
      // 如果启用了左树且指定了关联字段，把该字段预先注入查询模型中
      if (lc_lclist_1_prop_showTree.value && lc_lclist_1_prop_treeRelationField.value && lc_lclist_1_queryParams[lc_lclist_1_prop_treeRelationField.value] === undefined) {
        lc_lclist_1_queryParams[lc_lclist_1_prop_treeRelationField.value] = '';
      }
  
      // 异步加载所有有选项列的字典值
      for (const col of lc_lclist_1_listColumns.value) {
        if (lc_lclist_1_isOptionsField(col)) {
          await lc_lclist_1_loadFieldOptions(col);
        }
      }
      for (const col of lc_lclist_1_queryColumns.value) {
        if (lc_lclist_1_isOptionsField(col) && !lc_lclist_1_fieldOptions[col.columnName]) {
          await lc_lclist_1_loadFieldOptions(col);
        }
      }
  
      // 初始化高级搜索表单参数
      lc_lclist_1_advancedSearchFields.value.forEach(col => {
        if (col.componentType?.includes('date') || col.componentType?.includes('datetime') || col.componentType?.includes('time-picker') || col.componentType?.includes('time-range')) {
          lc_lclist_1_advancedParams[col.columnName + '_range'] = [];
        } else {
          lc_lclist_1_advancedParams[col.columnName] = '';
        }
      });
      if (lc_lclist_1_hasAuditStatus.value) {
        lc_lclist_1_advancedParams.audit_status = '';
      }
    } catch (e) {
      console.error('获取列表配置元数据失败:', e);
    } finally {
      lc_lclist_1_loading.value = false;
    }
  };
  
  /** 空串/null/undefined 不参与合并，避免盖掉 defaultQueryParams（导航树/外层过滤） */
  const lc_lclist_1_omitEmptyQueryValues = params => {
    const result = {};
    if (!params) return result;
    Object.keys(params).forEach(key => {
      const val = params[key];
      if (val !== '' && val !== null && val !== undefined) {
        result[key] = val;
      }
    });
    return result;
  };
  
  // 请求数据列表数据
  // 请求参数直接内联，避免局部变量与 handleExport 同名后被 dedupe/优化误删
  const lc_lclist_1_getList = async () => {
    lc_lclist_1_loading.value = true;
    try {
      // A. 数据服务接口模式
      if (lc_lclist_1_prop_serviceCode.value) {
        const payload = {
          page: lc_lclist_1_queryParams.pageNum,
          perPage: lc_lclist_1_queryParams.pageSize,
          ...lc_lclist_1_prop_defaultQueryParams.value,
          ...lc_lclist_1_omitEmptyQueryValues(lc_lclist_1_queryParams)
        };
        const res = await request({
          url: `/api/lc/data-service/${lc_lclist_1_prop_serviceCode.value}`,
          method: 'post',
          data: payload
        });
        if (res.code === 200) {
          const rows = Array.isArray(res.data) ? res.data : res.rows || res.data && (res.data.records || res.data.list) || [];
          lc_lclist_1_dataList.value = rows;
          lc_lclist_1_total.value = res.total || res.data && res.data.total || (Array.isArray(res.data) ? res.data.length : 0) || 0;
  
          // 兜底机制：若未配置列且列表有数据，自动通过第一行返回数据的 key 推导生成列
          if (lc_lclist_1_listColumns.value.length === 0 && rows.length > 0) {
            const firstRow = rows[0];
            lc_lclist_1_listColumns.value = Object.keys(firstRow).filter(key => !['id', 'createTime', 'updateTime', 'delFlag'].includes(key)).map(key => ({
              columnName: key,
              columnComment: lc_lclist_1_prop_labelsMap.value[key] || key,
              componentType: 'text'
            }));
          }
        }
      }
      // B. 传统物理表 CRUD 模式
      else if (lc_lclist_1_prop_tableName.value) {
        const res = await request({
          url: `/lowCode/data/${lc_lclist_1_prop_tableName.value}/list`,
          method: 'get',
          params: {
            ...lc_lclist_1_prop_defaultQueryParams.value,
            ...lc_lclist_1_omitEmptyQueryValues(lc_lclist_1_queryParams)
          }
        });
        if (res.code === 200) {
          lc_lclist_1_dataList.value = Array.isArray(res.data) ? res.data : res.rows || res.data && (res.data.records || res.data.list) || [];
          lc_lclist_1_total.value = res.total || (Array.isArray(res.data) ? res.data.length : 0) || res.data && res.data.total || 0;
        }
      }
    } catch (e) {
      console.error('获取列表数据失败:', e);
    } finally {
      lc_lclist_1_loading.value = false;
    }
  };
  
  // 行勾选改变事件
  const lc_lclist_1_handleSelectionChange = selection => {
    lc_lclist_1_selectedRows.value = selection;
    /* TODO[unpack]: 原事件 emit('selection-change', selection)，请在宿主页面接入 */undefined;
  };
  
  // 判断卡片是否被选中
  const lc_lclist_1_isSelected = row => {
    return lc_lclist_1_selectedRows.value.some(item => item.id === row.id);
  };
  
  // 卡片点击事件（切换选中状态）
  const lc_lclist_1_handleCardClick = row => {
    const index = lc_lclist_1_selectedRows.value.findIndex(item => item.id === row.id);
    if (index !== -1) {
      // 已选中，取消选中
      lc_lclist_1_selectedRows.value.splice(index, 1);
    } else {
      // 未选中，添加选中
      lc_lclist_1_selectedRows.value.push(row);
    }
    /* TODO[unpack]: 原事件 emit('selection-change', [...selectedRows.value])，请在宿主页面接入 */undefined;
    /* TODO[unpack]: 原事件 emit('row-click', row)，请在宿主页面接入 */undefined;
  };
  
  // 触发查询
  const lc_lclist_1_handleQuery = () => {
    lc_lclist_1_queryParams.pageNum = 1;
    lc_lclist_1_getList();
  };
  
  // 重置查询（含外层导航树写入的 defaultQueryParams）
  const lc_lclist_1_resetQuery = () => {
    lc_lclist_1_queryColumns.value.forEach(col => {
      delete lc_lclist_1_queryParams[col.columnName];
    });
    if (lc_lclist_1_prop_showTree.value && lc_lclist_1_prop_treeRelationField.value) {
      delete lc_lclist_1_queryParams[lc_lclist_1_prop_treeRelationField.value];
      if (lc_lclist_1_treeRef.value) {
        lc_lclist_1_treeRef.value.setCurrentKey(null);
      }
    }
    defaultQueryParams.value = {};
    navTreeRef.value?.setCurrentKey(null);
    lc_lclist_1_handleAdvancedReset();
    lc_lclist_1_queryParams.pageNum = 1;
    lc_lclist_1_getList();
  };
  
  // 工具栏/操作列行为抛出
  const lc_lclist_1_handleAdd = () => lc_lclist_1_openForm('add');
  const lc_lclist_1_handleView = row => lc_lclist_1_openForm('view', row);
  const lc_lclist_1_handleEdit = row => lc_lclist_1_openForm('edit', row);
  const lc_lclist_1_handleCopy = row => lc_lclist_1_openForm('copy', row);
  const lc_lclist_1_handleToolbarCopy = () => {
    if (lc_lclist_1_selectedRows.value.length === 1) {
      lc_lclist_1_handleCopy(lc_lclist_1_selectedRows.value[0]);
    }
  };
  
  // 行数据单条删除逻辑
  const lc_lclist_1_handleDelete = async row => {
    const actionTable = lc_lclist_1_getActionTableName();
    if (!row.id || !actionTable) return;
    try {
      await ElMessageBox.confirm('确认删除该记录吗？此操作不可逆。', '系统提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      });
      const res = await request({
        url: `/lowCode/data/${actionTable}/${row.id}`,
        method: 'delete'
      });
      if (res.code === 200) {
        ElMessage.success('删除成功');
        lc_lclist_1_getList();
      }
    } catch (e) {
      if (e !== 'cancel') console.error('删除单条数据失败:', e);
    }
  };
  
  // 批量数据删除逻辑
  const lc_lclist_1_handleBatchDelete = async () => {
    const actionTable = lc_lclist_1_getActionTableName();
    if (lc_lclist_1_selectedRows.value.length === 0 || !actionTable) return;
    const ids = lc_lclist_1_selectedRows.value.map(row => row.id).filter(Boolean);
    try {
      await ElMessageBox.confirm(`确认批量删除选中的 ${ids.length} 条数据吗？`, '系统提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      });
      const res = await request({
        url: `/lowCode/data/${actionTable}/batchDelete`,
        method: 'post',
        data: ids
      });
      if (res.code === 200) {
        ElMessage.success('批量删除成功');
        lc_lclist_1_selectedRows.value = [];
        lc_lclist_1_getList();
      }
    } catch (e) {
      if (e !== 'cancel') console.error('批量删除异常:', e);
    }
  };
  
  // 导出文件操作
  const lc_lclist_1_handleExport = () => {
    const actionTable = lc_lclist_1_getActionTableName();
    if (!actionTable) return;
    download(`/lowCode/data/${actionTable}/export`, {
      ...(lc_lclist_1_prop_defaultQueryParams.value || {}),
      ...lc_lclist_1_omitEmptyQueryValues(lc_lclist_1_queryParams)
    }, `列表_${Date.now()}.xlsx`, {
      method: 'get'
    });
  };
  
  // 获取自定义详情页信息
  const lc_lclist_1_loadCustomDetailPage = async () => {
    const tableName = lc_lclist_1_getActionTableName();
    if (!tableName) return;
    try {
      const res = await getCustomDetailPage({
        tableName,
        terminalType: 'pc'
      });
      if (res.code === 200 && res.data) {
        lc_lclist_1_customDetailRoutePath.value = res.data;
      }
    } catch (e) {
      console.error('获取自定义详情页配置失败:', e);
    }
  };
  onMounted(async () => {
    await lc_lclist_1_loadMetadata();
    await lc_lclist_1_loadTreeData();
    await lc_lclist_1_getList();
    await lc_lclist_1_loadCustomDetailPage();
  });
  
  // 监听外层传入默认过滤参数变化
  watch(() => lc_lclist_1_prop_defaultQueryParams.value, () => {
    lc_lclist_1_handleQuery();
  }, {
    deep: true
  });
  watch(() => lc_lclist_1_prop_showSearch.value, val => {
    lc_lclist_1_showSearch.value = val;
  });
  watch(() => lc_lclist_1_prop_pageSize.value, val => {
    lc_lclist_1_queryParams.pageSize = val || 10;
    lc_lclist_1_handleQuery();
  });
  
  // --- 导入功能实现 ---
  const lc_lclist_1_importUploadUrl = computed(() => {
    const table = lc_lclist_1_getActionTableName();
    const baseUrl = import.meta.env.VITE_APP_BASE_API || '';
    return baseUrl + `/lowCode/data/${table}/import`;
  });
  const lc_lclist_1_handleImport = () => {
    lc_lclist_1_importFile.value = null;
    lc_lclist_1_uploadRef.value?.clearFiles?.();
    lc_lclist_1_importDialogVisible.value = true;
  };
  const lc_lclist_1_downloadTemplate = () => {
    const table = lc_lclist_1_getActionTableName();
    if (!table) return;
    download(`/lowCode/data/${table}/importTemplate`, {}, `导入模板_${Date.now()}.xlsx`, {
      method: 'get'
    });
  };
  const lc_lclist_1_handleImportFileChange = file => {
    lc_lclist_1_importFile.value = file.raw;
  };
  const lc_lclist_1_handleImportSubmit = async () => {
    if (!lc_lclist_1_importFile.value) {
      ElMessage.warning('请选择要导入的文件');
      return;
    }
    lc_lclist_1_importLoading.value = true;
    try {
      const table = lc_lclist_1_getActionTableName();
      const formData = new FormData();
      formData.append('file', lc_lclist_1_importFile.value);
      const res = await request({
        url: `/lowCode/data/${table}/import`,
        method: 'post',
        data: formData,
        headers: {
          'Content-Type': 'multipart/form-data'
        }
      });
      if (res.code === 200) {
        ElMessage.success('数据导入成功');
        lc_lclist_1_importDialogVisible.value = false;
        lc_lclist_1_getList();
      } else {
        ElMessage.error(res.msg || '数据导入失败');
      }
    } catch (e) {
      console.error('导入数据出错:', e);
      ElMessage.error('导入失败');
    } finally {
      lc_lclist_1_importLoading.value = false;
    }
  };
  
  // --- 批量修改功能实现 ---
  const lc_lclist_1_handleBatchSubmit = async () => {
    if (!lc_lclist_1_batchForm.field) {
      ElMessage.warning('请选择要批量修改的字段');
      return;
    }
    if (lc_lclist_1_batchForm.value === undefined || lc_lclist_1_batchForm.value === '') {
      ElMessage.warning('请输入新值');
      return;
    }
    let targetIds = [];
    if (lc_lclist_1_batchForm.scope === 'selected') {
      targetIds = lc_lclist_1_selectedRows.value.map(row => row.id).filter(Boolean);
      if (targetIds.length === 0) {
        ElMessage.warning('请先选择要修改的数据行');
        return;
      }
    } else {
      targetIds = lc_lclist_1_dataList.value.map(row => row.id).filter(Boolean);
      if (targetIds.length === 0) {
        ElMessage.warning('当前列表无数据');
        return;
      }
    }
    lc_lclist_1_batchSubmitting.value = true;
    try {
      const table = lc_lclist_1_getActionTableName();
      const payload = targetIds.map(id => ({
        id,
        [lc_lclist_1_batchForm.field]: lc_lclist_1_batchForm.value
      }));
      const res = await request({
        url: `/lowCode/data/${table}/batch`,
        method: 'put',
        data: payload
      });
      if (res.code === 200) {
        ElMessage.success('批量更新成功');
        lc_lclist_1_showBatchDialog.value = false;
        lc_lclist_1_getList();
      } else {
        ElMessage.error(res.msg || '批量更新失败');
      }
    } catch (e) {
      console.error('批量修改发生异常:', e);
    } finally {
      lc_lclist_1_batchSubmitting.value = false;
    }
  };
  
  // --- 审核/工作流审批功能实现 ---
  const lc_lclist_1_getModelId = async () => {
    const table = lc_lclist_1_getActionTableName();
    if (!table) return null;
    try {
      const res = await request({
        url: `/lowCode/model/table/info/${table}`,
        method: 'get'
      });
      if (res.code === 200 && res.data) {
        return res.data.id;
      }
    } catch (e) {
      console.error('获取模型信息失败:', e);
    }
    return null;
  };
  const lc_lclist_1_showBatchFlowResult = (res, actionLabel) => {
    if (res.code !== 200) {
      ElMessage.error(res.msg || `${actionLabel}失败`);
      return;
    }
    const result = res.data || {};
    const successCount = result.successCount || 0;
    const failCount = result.failCount || 0;
    if (failCount > 0) {
      ElMessage.warning(`${actionLabel}完成：成功 ${successCount} 条，失败 ${failCount} 条`);
    } else {
      ElMessage.success(`${actionLabel}成功，共 ${successCount} 条`);
    }
    lc_lclist_1_getList();
  };
  const lc_lclist_1_handleSubmit = async row => {
    try {
      await ElMessageBox.confirm('确认提交审核吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      });
      const modelId = await lc_lclist_1_getModelId();
      if (!modelId) {
        ElMessage.error('无法获取该低代码模块的模型ID，无法提审');
        return;
      }
      const res = await request({
        url: '/api/lc/flow/submit',
        method: 'post',
        data: {
          modelId,
          recordId: row.id
        }
      });
      if (res.code === 200) {
        ElMessage.success('提交审核成功');
        lc_lclist_1_getList();
      } else {
        ElMessage.error(res.msg || '提交审核失败');
      }
    } catch (e) {
      if (e !== 'cancel') console.error(e);
    }
  };
  const lc_lclist_1_handleAudit = row => {
    lc_lclist_1_openForm('audit', row);
  };
  const lc_lclist_1_handleBatchSubmitReview = async () => {
    const rows = lc_lclist_1_selectedRows.value.filter(row => row.audit_status == '0' || !row.audit_status);
    if (rows.length === 0) {
      ElMessage.warning('请勾选处于“待提交”状态的数据');
      return;
    }
    try {
      await ElMessageBox.confirm(`确认批量提交这 ${rows.length} 条数据进行审核吗？`, '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      });
      const modelId = await lc_lclist_1_getModelId();
      if (!modelId) {
        ElMessage.error('获取模型ID失败');
        return;
      }
      const res = await request({
        url: '/api/lc/flow/batchSubmit',
        method: 'post',
        data: {
          modelId,
          recordIds: rows.map(r => r.id)
        }
      });
      lc_lclist_1_showBatchFlowResult(res, '批量提审');
    } catch (e) {
      if (e !== 'cancel') console.error(e);
    }
  };
  const lc_lclist_1_handleBatchAudit = async () => {
    const rows = lc_lclist_1_selectedRows.value.filter(row => row.audit_status == '1');
    if (rows.length === 0) {
      ElMessage.warning('请勾选处于“审核中”状态的数据');
      return;
    }
    try {
      const modelId = await lc_lclist_1_getModelId();
      if (!modelId) {
        ElMessage.error('获取模型ID失败');
        return;
      }
      const todoRes = await request({
        url: '/flow/execute/toDoPage',
        method: 'get',
        params: {
          pageNum: 1,
          pageSize: 999
        }
      });
      const todoList = todoRes.rows || [];
      const businessIdSet = new Set(rows.map(row => `${modelId}:${row.id}`));
      const taskMap = new Map();
      todoList.forEach(task => {
        if (task.businessId && businessIdSet.has(task.businessId)) {
          taskMap.set(task.businessId, task.id);
        }
      });
      const paramsList = [];
      const missingIds = [];
      rows.forEach(row => {
        const businessId = `${modelId}:${row.id}`;
        const taskId = taskMap.get(businessId);
        if (taskId) {
          paramsList.push({
            modelId,
            recordId: row.id,
            taskId,
            message: '同意',
            data: {}
          });
        } else {
          missingIds.push(row.id);
        }
      });
      if (paramsList.length === 0) {
        ElMessage.warning('未找到对应的待审批任务，请确认您是否拥有该节点的审批权限');
        return;
      }
      const confirmMsg = missingIds.length > 0 ? `共勾选 ${rows.length} 条，可办理 ${paramsList.length} 条（有 ${missingIds.length} 条无待办任务将被跳过），确认批量审核通过吗？` : `确认批量审核通过这 ${paramsList.length} 条数据吗？`;
      await ElMessageBox.confirm(confirmMsg, '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      });
      const res = await request({
        url: '/api/lc/flow/batchApprove',
        method: 'post',
        data: paramsList
      });
      lc_lclist_1_showBatchFlowResult(res, '批量审核');
    } catch (e) {
      if (e !== 'cancel') {
        console.error(e);
        ElMessage.error('获取待办任务失败或批量审核失败');
      }
    }
  };
  
  // --- 高级搜索功能实现 ---
  const lc_lclist_1_handleAdvancedQuery = () => {
    lc_lclist_1_advancedSearchFields.value.forEach(col => {
      const rangeVal = lc_lclist_1_advancedParams[col.columnName + '_range'];
      if ((col.componentType?.includes('date') || col.componentType?.includes('datetime') || col.componentType?.includes('time-picker') || col.componentType?.includes('time-range')) && Array.isArray(rangeVal) && rangeVal.length === 2) {
        lc_lclist_1_queryParams[col.columnName] = `${rangeVal[0]},${rangeVal[1]}`;
      } else if (lc_lclist_1_advancedParams[col.columnName] !== undefined && lc_lclist_1_advancedParams[col.columnName] !== '') {
        lc_lclist_1_queryParams[col.columnName] = lc_lclist_1_advancedParams[col.columnName];
      } else {
        lc_lclist_1_queryParams[col.columnName] = '';
      }
    });
    if (lc_lclist_1_hasAuditStatus.value) {
      if (lc_lclist_1_advancedParams.audit_status !== undefined && lc_lclist_1_advancedParams.audit_status !== '') {
        lc_lclist_1_queryParams.audit_status = lc_lclist_1_advancedParams.audit_status;
      } else {
        lc_lclist_1_queryParams.audit_status = '';
      }
    }
    lc_lclist_1_showAdvancedQuery.value = false;
    lc_lclist_1_queryParams.pageNum = 1;
    lc_lclist_1_getList();
  };
  const lc_lclist_1_handleAdvancedReset = () => {
    lc_lclist_1_advancedSearchFields.value.forEach(col => {
      if (col.componentType?.includes('date') || col.componentType?.includes('datetime') || col.componentType?.includes('time-picker') || col.componentType?.includes('time-range')) {
        lc_lclist_1_advancedParams[col.columnName + '_range'] = [];
      } else {
        lc_lclist_1_advancedParams[col.columnName] = '';
      }
      delete lc_lclist_1_queryParams[col.columnName];
    });
    if (lc_lclist_1_hasAuditStatus.value) {
      lc_lclist_1_advancedParams.audit_status = '';
      delete lc_lclist_1_queryParams.audit_status;
    }
  };
  const queryParams = reactive({
    pageNum: 1,
    pageSize: 10,
    audit_status: ''
  });
  
  const queryForm = reactive({
    pageNum: 1,
    pageSize: 10
  });
  </script>
  
  <style scoped>
  .report-portal-page {
    display: flex;
    height: calc(100vh - 84px);
    overflow: hidden;
    gap: 0;
  }
  
  /* 左侧导航树区域 */
  .zone-left_nav {
    width: 260px;
    min-width: 260px;
    height: 100%;
    background-color: #f5f7fa;
    padding: 12px;
    overflow-y: auto;
    border-right: 1px solid #e4e7ed;
  }
  
  .nav-tree-header {
    padding: 8px 0 12px 0;
    border-bottom: 1px solid #dcdfe6;
    margin-bottom: 12px;
  }
  
  .nav-tree-header h3 {
    margin: 0;
    font-size: 16px;
    font-weight: 600;
    color: #303133;
  }
  
  .custom-nav-tree {
    background: transparent;
  }
  
  .custom-nav-tree :deep(.el-tree-node__content) {
    height: auto;
    padding: 4px 0;
  }
  
  .tree-year-node {
    padding: 6px 8px;
    font-weight: 600;
    color: #303133;
    font-size: 14px;
  }
  
  .tree-type-card {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 8px 12px;
    margin: 4px 0;
    border-radius: 8px;
    border: 1px solid #e4e7ed;
    background-color: #ffffff;
    transition: all 0.2s;
  }
  
  .tree-type-card:hover {
    border-color: #409eff;
    box-shadow: 0 2px 8px rgba(64, 158, 255, 0.15);
  }
  
  .type-card-left {
    flex: 1;
  }
  
  .type-name {
    font-weight: 600;
    font-size: 13px;
    color: #303133;
  }
  
  .type-card-right {
    margin-left: 8px;
  }
  
  .status-tag {
    white-space: nowrap;
  }
  
  /* 右侧主内容区域 */
  .zone-right_main {
    flex: 1;
    display: flex;
    flex-direction: column;
    height: 100%;
    overflow: hidden;
    padding: 16px;
    gap: 16px;
  }
  
  /* 查询条件与操作按钮区 */
  .zone-right_query {
    flex-shrink: 0;
  }
  
  .query-toolbar-row {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    align-items: center;
  }
  
  /* 数据分页列表区 */
  .zone-right_list {
    flex: 1;
    overflow-y: auto;
    min-height: 0;
  }
  
  .zone-right_list :deep(.lc-list-container) {
    height: 100%;
  }
  
  .zone-right_list :deep(.lc-list-layout) {
    height: 100%;
  }
  
  .zone-right_list :deep(.lc-list-main) {
    height: 100%;
    display: flex;
    flex-direction: column;
  }
  
  .zone-right_list :deep(.data-view-wrapper) {
    flex: 1;
    overflow-y: auto;
    min-height: 0;
  }
  
  /* 卡片样式 */
  .report-card {
    margin-bottom: 16px;
    cursor: pointer;
    transition: all 0.3s;
  }
  
  .report-card.card-selected {
    border-color: #409eff;
    box-shadow: 0 4px 16px rgba(64, 158, 255, 0.25);
  }
  
  .card-main {
    display: flex;
    justify-content: space-between;
    align-items: flex-start;
  }
  
  .card-left {
    flex: 1;
  }
  
  .card-title {
    font-size: 16px;
    font-weight: 700;
    color: #303133;
    margin-bottom: 12px;
    cursor: pointer;
  }
  
  .card-title:hover {
    color: #409eff;
  }
  
  .card-info-row {
    display: flex;
    align-items: center;
    margin-bottom: 6px;
    font-size: 13px;
    color: #606266;
  }
  
  .info-label {
    color: #909399;
    margin-right: 4px;
    white-space: nowrap;
  }
  
  .card-right {
    display: flex;
    flex-direction: column;
    gap: 8px;
    margin-left: 16px;
  }
  
  .card-module-buttons {
    margin-top: 12px;
    padding-top: 12px;
    border-top: 1px dashed #e4e7ed;
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }
  
  /* --- 解包自 lc-lcbutton 类型 --- */
  .lc_lcbutton-wrapper .lc-button {
    transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);
  }
  .lc_lcbutton-wrapper .lc-button:hover:not(.is-disabled):not(.is-loading) {
    transform: translateY(-2px);
    box-shadow: 0 4px 12px rgba(0, 0, 0, 0.12);
  }
  
  /* --- 解包自 lc-lclist 类型 --- */
  /* ========== 基础样式 ========== */
  .lc_lclist-wrapper .lc-list-container {
    width: 100%;
    padding: 10px;
    box-sizing: border-box;
  }
  
  .lc_lclist-wrapper .lc-list-layout {
    display: flex;
    width: 100%;
    gap: 20px;
    position: relative;
  }
  
  .lc_lclist-wrapper .lc-tree-aside {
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
  
  .lc_lclist-wrapper .lc-tree-aside.is-collapsed {
    width: 0;
    padding: 0;
    border: none;
    overflow: hidden;
  }
  
  .lc_lclist-wrapper .tree-aside-header {
    margin-bottom: 12px;
  }
  
  .lc_lclist-wrapper .tree-aside-title {
    font-size: 14px;
    font-weight: 600;
    color: var(--el-text-color-primary);
    display: block;
    margin-bottom: 8px;
  }
  
  .lc_lclist-wrapper .tree-search-input {
    width: 100%;
  }
  
  .lc_lclist-wrapper .tree-aside-body {
    flex: 1;
    overflow: hidden;
    margin-top: 10px;
  }
  
  .lc_lclist-wrapper .lc-tree-component {
    background: transparent;
  }
  
  .lc_lclist-wrapper .tree-toggle-handle {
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
  
  .lc_lclist-wrapper .tree-toggle-handle.is-collapsed {
    left: -10px;
    border-left: 1px solid var(--el-border-color-light);
    border-radius: 8px;
  }
  
  .lc_lclist-wrapper .tree-toggle-handle:hover {
    color: var(--el-color-primary);
    background: var(--el-color-primary-light-9);
  }
  
  .lc_lclist-wrapper .lc-list-main {
    flex: 1;
    min-width: 0;
    overflow: hidden;
    transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);
  }
  
  /* 紧凑模式：嵌入 lc-relate-form-list 等窄容器，高度随内容撑开，由外层滚动 */
  .lc_lclist-wrapper .layout-compact .lc-list-main {
    flex: none;
    height: auto;
    overflow: visible;
  }
  
  .lc_lclist-wrapper .layout-compact .lc-tree-aside {
    height: auto;
    max-height: 280px;
  }
  
  .lc_lclist-wrapper .query-form {
    background: var(--el-fill-color-blank);
    border: 1px solid var(--el-border-color-light);
    border-radius: 8px;
    padding: 18px 18px 0;
    margin-bottom: 15px;
  }
  
  .lc_lclist-wrapper :deep(.query-form .el-form-item) {
    margin-right: 18px;
    margin-bottom: 18px;
  }
  
  .lc_lclist-wrapper :deep(.query-form .el-form-item__label) {
    white-space: nowrap;
  }
  
  .lc_lclist-wrapper :deep(.query-form .el-input),.lc_lclist-wrapper 
  :deep(.query-form .el-select),.lc_lclist-wrapper 
  :deep(.query-form .el-cascader),.lc_lclist-wrapper 
  :deep(.query-form .el-date-picker) {
    width: 180px;
  }
  
  .lc_lclist-wrapper .data-view-wrapper {
    overflow-x: auto;
  }
  
  .lc_lclist-wrapper :deep(.el-table th),.lc_lclist-wrapper 
  :deep(.el-table td) {
    white-space: nowrap;
  }
  
  .lc_lclist-wrapper .table-toolbar {
    display: flex;
    flex-wrap: wrap;
    gap: 10px;
    margin-bottom: 15px;
  }
  
  .lc_lclist-wrapper .toolbar-left-actions {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }
  
  .lc_lclist-wrapper .lc-card-item {
    position: relative;
    height: 100%;
    display: flex;
    flex-direction: column;
    justify-content: space-between;
    transition: all 0.3s ease;
  }
  
  .lc_lclist-wrapper .card-top-right-edit {
    position: absolute;
    top: 10px;
    right: 10px;
    z-index: 1;
  }
  
  .lc_lclist-wrapper .lc-card-item :deep(.el-card__body) {
    display: flex;
    flex-direction: column;
    height: 100%;
    padding: 14px 16px;
  }
  
  .lc_lclist-wrapper .card-content-click-area {
    flex: 1;
    cursor: pointer;
    min-height: 0;
  }
  
  .lc_lclist-wrapper .card-header-title {
    font-weight: 600;
    font-size: 15px;
    border-bottom: 1px solid var(--el-border-color-light);
    padding-bottom: 8px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  
  .lc_lclist-wrapper .card-fields {
    font-size: 13px;
    color: var(--el-text-color-regular);
    line-height: 1.8;
    margin-top: 10px;
  }
  
  .lc_lclist-wrapper .card-field-line {
    margin-bottom: 6px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  
  .lc_lclist-wrapper .card-field-label {
    font-weight: 500;
    color: var(--el-text-color-secondary);
  }
  
  .lc_lclist-wrapper .card-actions {
    margin-top: 12px;
    padding-top: 10px;
    border-top: 1px solid var(--el-border-color-lighter);
    display: flex;
    flex-wrap: wrap;
    justify-content: flex-end;
    align-items: center;
    gap: 6px;
  }
  
  .lc_lclist-wrapper .lc-card-item.card-selected {
    border: 2px solid var(--el-color-primary);
    box-shadow: 0 4px 12px rgba(64, 128, 255, 0.2);
  }
  
  .lc_lclist-wrapper .lc-card-item:hover {
    box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  }
  
  /* ========== 标准模式 (layout-standard) ========== */
  .lc_lclist-wrapper .layout-standard .lc-list-container {
    /* 标准模式：无特殊限制 */
  }
  
  /* ========== 紧凑模式 (layout-compact) - 适用于狭窄区域 ========== */
  .lc_lclist-wrapper .layout-compact .lc-list-container {
    padding: 6px;
  }
  
  .lc_lclist-wrapper .layout-compact .lc-list-layout {
    gap: 10px;
  }
  
  .lc_lclist-wrapper .layout-compact .lc-tree-aside {
    width: 180px;
    padding: 10px;
  }
  
  .lc_lclist-wrapper .layout-compact .tree-toggle-handle {
    left: 168px;
  }
  
  .lc_lclist-wrapper .layout-compact .query-form {
    padding: 10px 10px 0;
    margin-bottom: 10px;
  }
  
  .lc_lclist-wrapper .layout-compact :deep(.query-form .el-form-item) {
    margin-right: 10px;
    margin-bottom: 10px;
  }
  
  .lc_lclist-wrapper .layout-compact :deep(.query-form .el-input),.lc_lclist-wrapper 
  .layout-compact :deep(.query-form .el-select),.lc_lclist-wrapper 
  .layout-compact :deep(.query-form .el-cascader),.lc_lclist-wrapper 
  .layout-compact :deep(.query-form .el-date-picker) {
    width: 120px;
  }
  
  .lc_lclist-wrapper .layout-compact .table-toolbar {
    margin-bottom: 10px;
    gap: 6px;
  }
  
  .lc_lclist-wrapper .layout-compact .toolbar-left-actions {
    gap: 6px;
  }
  
  .lc_lclist-wrapper .layout-compact :deep(.el-button) {
    padding: 7px 12px;
    font-size: 13px;
  }
  
  .lc_lclist-wrapper .layout-compact :deep(.el-table) {
    font-size: 13px;
  }
  
  .lc_lclist-wrapper .layout-compact :deep(.el-table th),.lc_lclist-wrapper 
  .layout-compact :deep(.el-table td) {
    padding: 8px 0;
  }
  
  .lc_lclist-wrapper .layout-compact :deep(.el-pagination) {
    padding: 8px 5px;
  }
  
  .lc_lclist-wrapper :deep(.lc-form-dialog) {
    display: flex;
    flex-direction: column;
    max-height: 80vh;
  }
  
  .lc_lclist-wrapper :deep(.lc-form-dialog .el-dialog__body) {
    flex: 1;
    overflow-y: auto;
  }
  
  /* 解包外层 wrapper 透传宿主固定高度，避免分页被裁切 */
  .lc_lclist-wrapper {
    width: 100%;
    min-height: 0;
    box-sizing: border-box;
  }
  .lc_lclist-wrapper:has(> .lc-list-container.layout-standard) {
    height: 100%;
    display: flex;
    flex-direction: column;
  }
  .lc_lclist-wrapper:has(> .lc-list-container.layout-standard) > .lc-list-container {
    flex: 1;
    min-height: 0;
    height: 100%;
    display: flex;
    flex-direction: column;
  }
  .lc_lclist-wrapper > .lc-list-container.layout-standard > .lc-list-layout {
    flex: 1;
    min-height: 0;
    height: 100%;
  }
  .lc_lclist-wrapper .layout-standard > .lc-list-layout > .lc-list-main {
    display: flex;
    flex-direction: column;
    min-height: 0;
    height: 100%;
    overflow: hidden;
  }
  .lc_lclist-wrapper .layout-standard .data-view-wrapper {
    flex: 1;
    min-height: 0;
    overflow: auto;
  }
  </style>