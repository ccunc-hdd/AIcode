<template>
  <div class="jgbsgzt-page">
    <!-- 上方报送基本信息栏 -->
    <div class="header-bar">
      <div class="header-left">
        <el-descriptions :column="4" size="small" border>
          <el-descriptions-item label="报送名称">
            <span class="bold-text">{{ reportInfo.title || '-' }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="报送年度">{{ reportInfo.reportyear || '-' }}</el-descriptions-item>
          <el-descriptions-item label="报送类型">{{ reportInfo.infotype || '-' }}</el-descriptions-item>
          <el-descriptions-item label="机构名称">{{ reportInfo.jgmc || '-' }}</el-descriptions-item>
          <el-descriptions-item label="机构代码">{{ reportInfo.orgcode || '-' }}</el-descriptions-item>
          <el-descriptions-item label="提交状态">
            <el-tag :type="reportInfo.submit_status === '已提交' ? 'success' : 'info'" size="small">
              {{ reportInfo.submit_status || '未提交' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="报送完成进度">
            <el-progress
              :percentage="reportInfo.progress_rate || 0"
              :format="() => `${reportInfo.filled_count || 0}/${reportInfo.total_count || 0}`"
              :stroke-width="16"
              style="width: 180px"
            />
          </el-descriptions-item>
          <el-descriptions-item label="修改时间">{{ reportInfo.modifydate || '-' }}</el-descriptions-item>
        </el-descriptions>
      </div>
      <div class="header-right">
        <div ref="lc_lcbutton_1" class="lc_lcbutton-wrapper lc_lcbutton_1-wrapper">
          <el-button
            :type="lc_lcbutton_1_prop_type"
            :icon="lc_lcbutton_1_iconComponent"
            :plain="lc_lcbutton_1_prop_plain"
            :round="lc_lcbutton_1_prop_round"
            :circle="lc_lcbutton_1_prop_circle"
            :size="lc_lcbutton_1_prop_size"
            :disabled="lc_lcbutton_1_prop_disabled"
            :loading="lc_lcbutton_1_prop_loading"
            :autofocus="lc_lcbutton_1_prop_autofocus"
            :native-type="lc_lcbutton_1_prop_nativeType"
            class="lc-button"
            @click="lc_lcbutton_1_handleClick"
          >
            <slot>{{ lc_lcbutton_1_prop_name }}</slot>
          </el-button>
        </div>
      </div>
    </div>

    <!-- 下方模块编辑区 -->
    <div class="main-area">
      <div ref="lc_lcrelateformlist_1" class="lc_lcrelateformlist-wrapper lc_lcrelateformlist_1-wrapper">
        <div class="lc-relate-form-list-container" v-loading="lc_lcrelateformlist_1_loading">
          <div class="relate-tabs-layout" :class="`is-${lc_lcrelateformlist_1_prop_tabPosition}`">
            <el-tabs
              v-if="lc_lcrelateformlist_1_fieldConfigs.length > 1 || (lc_lcrelateformlist_1_fieldConfigs.length === 1 && lc_lcrelateformlist_1_prop_alwaysShowTab)"
              v-model="lc_lcrelateformlist_1_activeTab"
              :tab-position="lc_lcrelateformlist_1_prop_tabPosition"
              :type="lc_lcrelateformlist_1_prop_tabType"
              class="custom-tabs nav-only-tabs"
            >
              <el-tab-pane
                v-for="field in lc_lcrelateformlist_1_fieldConfigs"
                :key="field.columnName"
                :label="lc_lcrelateformlist_1_getFieldLabel(field)"
                :name="field.columnName"
              />
            </el-tabs>

            <div v-if="lc_lcrelateformlist_1_activeField" class="tab-content-pane shared-relate-content">
              <template v-if="lc_lcrelateformlist_1_isOneToOne(lc_lcrelateformlist_1_activeField)">
                <div class="relate-single-form-wrapper animate-fade-in">
                  <div ref="lc_lcform_1" class="lc_lcform-wrapper lc_lcform_1-wrapper">
                    <div class="lc-form-wrapper" :class="`layout-${lc_lcform_1_prop_layoutMode}`" v-loading="lc_lcform_1_loading">
                      <el-form ref="lc_lcform_1_formRef" :model="lc_lcform_1_form" :rules="lc_lcform_1_rules" label-width="120px">
                        <el-row :gutter="20">
                          <el-col
                            v-for="col in lc_lcform_1_activeColumns"
                            :key="col.columnName"
                            :span="lc_lcform_1_isFullRow(col) ? 24 : 12"
                          >
                            <el-form-item :label="col.columnComment" :prop="col.columnName">
                              <!-- 1. 只读详情状态展示 -->
                              <template v-if="lc_lcform_1_isReadOnly">
                                <!-- 富文本只读 -->
                                <div v-if="col.componentType === 'editor'" v-html="lc_lcform_1_form[col.columnName]" class="editor-content-view"></div>
                                <!-- 代码编辑器只读 -->
                                <MonacoEditor v-else-if="col.componentType === 'code-editor'" v-model="lc_lcform_1_form[col.columnName]" language="javascript" height="150px" :read-only="true" />
                                <!-- 图片上传只读 -->
                                <image-upload v-else-if="col.componentType === 'upload-image' || col.componentType === 'image' || col.componentType === 'image-upload'" v-model="lc_lcform_1_form[col.columnName]" :disabled="true" />
                                <!-- 音频上传只读 -->
                                <audio-upload v-else-if="col.componentType === 'audio'" v-model="lc_lcform_1_form[col.columnName]" :disabled="true" />
                                <!-- 视频上传只读 -->
                                <video-upload v-else-if="col.componentType === 'video'" v-model="lc_lcform_1_form[col.columnName]" :disabled="true" />
                                <!-- 文件上传只读 -->
                                <file-upload v-else-if="col.componentType === 'upload-file' || col.componentType === 'file' || col.componentType === 'upload'" v-model="lc_lcform_1_form[col.columnName]" :disabled="true" />
                                <!-- 关联字段只读 -->
                                <RelatedField v-else-if="col.componentType === 'related' || col.relate || col.componentType === 'input-relate' || col.componentType === 'relate-user'" v-model="lc_lcform_1_form[col.columnName]" :table-name="lc_lcform_1_prop_tableName" :column-name="col.columnName" :dialog-type="col.relateType || 'select'" :show-type="(col.relateType || 'select') === 'select' ? 'title' : 'table'" :disabled="true" />
                                <!-- 多选框只读 -->
                                <el-checkbox v-else-if="col.componentType === 'checkbox'" v-model="lc_lcform_1_form[col.columnName]" :label="col.columnComment" :disabled="true" />
                                <!-- 开关只读 -->
                                <el-switch v-else-if="col.componentType === 'switch'" v-model="lc_lcform_1_form[col.columnName]" :disabled="true" />
                                <!-- 评分只读 -->
                                <el-rate v-else-if="col.componentType === 'rate'" v-model="lc_lcform_1_form[col.columnName]" :disabled="true" />
                                <!-- 滑块只读 -->
                                <el-slider v-else-if="col.componentType === 'slider'" v-model="lc_lcform_1_form[col.columnName]" :disabled="true" />
                                <!-- 颜色选择只读 -->
                                <el-color-picker v-else-if="col.componentType === 'color-picker'" v-model="lc_lcform_1_form[col.columnName]" :disabled="true" />
                                <!-- 穿梭框只读 -->
                                <div v-else-if="col.componentType === 'transfer'">{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions[col.columnName], lc_lcform_1_form[col.columnName]) }}</div>
                                <!-- 选项翻译只读 -->
                                <span v-else-if="lc_lcform_1_isOptionsField(col)">{{ lc_lcform_1_getLabel(lc_lcform_1_fieldOptions[col.columnName], lc_lcform_1_form[col.columnName]) }}</span>
                                <!-- 普通文本 -->
                                <span v-else class="text-detail">{{ lc_lcform_1_form[col.columnName] }}</span>
                              </template>

                              <!-- 2. 可编辑模式（新增/修改/复制） -->
                              <template v-else>
                                <!-- 单行文本 -->
                                <el-input v-if="col.componentType === 'input-text' || col.componentType === 'input' || !col.componentType" v-model="lc_lcform_1_form[col.columnName]" :placeholder="'请输入' + col.columnComment" />
                                <!-- 文本域 -->
                                <el-input v-else-if="col.componentType === 'textarea'" type="textarea" :rows="3" v-model="lc_lcform_1_form[col.columnName]" :placeholder="'请输入' + col.columnComment" />
                                <!-- 数字输入 -->
                                <el-input-number v-else-if="col.componentType === 'input-number'" v-model="lc_lcform_1_form[col.columnName]" :placeholder="'请输入' + col.columnComment" style="width: 100%" />
                                <!-- 下拉选择 -->
                                <el-select v-else-if="col.componentType === 'select' || col.componentType === 'options'" v-model="lc_lcform_1_form[col.columnName]" :placeholder="'请选择' + col.columnComment" style="width: 100%" clearable>
                                  <el-option v-for="opt in lc_lcform_1_fieldOptions[col.columnName] || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.label || opt.name" :value="opt.id !== undefined ? opt.id : opt.value" />
                                </el-select>
                                <!-- 级联选择（分类树数据） -->
                                <el-cascader v-else-if="col.componentType === 'cascader'" v-model="lc_lcform_1_form[col.columnName]" :options="lc_lcform_1_fieldOptions[col.columnName] || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" :placeholder="'请选择' + col.columnComment" style="width: 100%" clearable />
                                <!-- 树选择 -->
                                <el-tree-select v-else-if="col.componentType === 'tree-select'" v-model="lc_lcform_1_form[col.columnName]" :data="lc_lcform_1_fieldOptions[col.columnName] || []" :props="{ label: 'label', value: 'id', children: 'children' }" :placeholder="'请选择' + col.columnComment" style="width: 100%" clearable />
                                <!-- 单选按钮 -->
                                <el-radio-group v-else-if="col.componentType === 'radio'" v-model="lc_lcform_1_form[col.columnName]">
                                  <el-radio v-for="opt in lc_lcform_1_fieldOptions[col.columnName] || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-radio>
                                </el-radio-group>
                                <!-- 单个多选框 -->
                                <el-checkbox v-else-if="col.componentType === 'checkbox'" v-model="lc_lcform_1_form[col.columnName]" :label="col.columnComment" />
                                <!-- 多选框组 -->
                                <el-checkbox-group v-else-if="col.componentType === 'checkbox-group'" v-model="lc_lcform_1_form[col.columnName]">
                                  <el-checkbox v-for="opt in lc_lcform_1_fieldOptions[col.columnName] || []" :key="opt.id !== undefined ? opt.id : opt.value" :label="opt.id !== undefined ? opt.id : opt.value">{{ opt.label || opt.name }}</el-checkbox>
                                </el-checkbox-group>
                                <!-- 开关 -->
                                <el-switch v-else-if="col.componentType === 'switch'" v-model="lc_lcform_1_form[col.columnName]" />
                                <!-- 日期选择 -->
                                <el-date-picker v-else-if="col.componentType === 'date' || col.componentType === 'date-picker'" v-model="lc_lcform_1_form[col.columnName]" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" style="width: 100%" />
                                <!-- 日期时间选择 -->
                                <el-date-picker v-else-if="col.componentType === 'datetime' || col.componentType === 'datetime-picker'" v-model="lc_lcform_1_form[col.columnName]" type="datetime" format="YYYY-MM-DD HH:mm:ss" value-format="YYYY-MM-DD HH:mm:ss" placeholder="选择日期时间" style="width: 100%" />
                                <!-- 时间选择 -->
                                <el-time-picker v-else-if="col.componentType === 'time-picker'" v-model="lc_lcform_1_form[col.columnName]" placeholder="选择时间" style="width: 100%" value-format="HH:mm:ss" />
                                <!-- 固定时间选择 -->
                                <el-time-select v-else-if="col.componentType === 'time-select'" v-model="lc_lcform_1_form[col.columnName]" placeholder="选择时间" style="width: 100%" />
                                <!-- 评分 -->
                                <el-rate v-else-if="col.componentType === 'rate'" v-model="lc_lcform_1_form[col.columnName]" />
                                <!-- 滑块 -->
                                <el-slider v-else-if="col.componentType === 'slider'" v-model="lc_lcform_1_form[col.columnName]" />
                                <!-- 颜色选择 -->
                                <el-color-picker v-else-if="col.componentType === 'color-picker'" v-model="lc_lcform_1_form[col.columnName]" />
                                <!-- 穿梭框 -->
                                <el-transfer v-else-if="col.componentType === 'transfer'" v-model="lc_lcform_1_form[col.columnName]" :data="lc_lcform_1_fieldOptions[col.columnName] || []" :props="{ label: 'label', key: 'id' }" />
                                <!-- 富文本编辑器 -->
                                <Editor v-else-if="col.componentType === 'editor'" v-model="lc_lcform_1_form[col.columnName]" :min-height="300" />
                                <!-- 代码编辑器 -->
                                <MonacoEditor v-else-if="col.componentType === 'code-editor'" v-model="lc_lcform_1_form[col.columnName]" language="javascript" height="500px" />
                                <!-- 关联字段弹窗选择 -->
                                <RelatedField v-else-if="col.componentType === 'related' || col.relate || col.componentType === 'input-relate' || col.componentType === 'relate-user'" v-model="lc_lcform_1_form[col.columnName]" :table-name="lc_lcform_1_prop_tableName" :column-name="col.columnName" :dialog-type="col.relateType || 'select'" :show-type="(col.relateType || 'select') === 'select' ? 'title' : 'table'" :placeholder="'请选择' + col.columnComment" />
                                <!-- 图片上传 -->
                                <image-upload v-else-if="col.componentType === 'upload-image' || col.componentType === 'image' || col.componentType === 'image-upload'" v-model="lc_lcform_1_form[col.columnName]" :action="lc_lcform_1_getUploadAction()" />
                                <!-- 音频上传 -->
                                <audio-upload v-else-if="col.componentType === 'audio'" v-model="lc_lcform_1_form[col.columnName]" :action="lc_lcform_1_getUploadAction()" />
                                <!-- 视频上传 -->
                                <video-upload v-else-if="col.componentType === 'video'" v-model="lc_lcform_1_form[col.columnName]" :action="lc_lcform_1_getUploadAction()" />
                                <!-- 文件上传 -->
                                <file-upload v-else-if="col.componentType === 'upload-file' || col.componentType === 'file' || col.componentType === 'upload'" v-model="lc_lcform_1_form[col.columnName]" :action="lc_lcform_1_getUploadAction()" />
                                <!-- 城市选择 -->
                                <city-select v-else-if="col.componentType === 'city-select'" v-model="lc_lcform_1_form[col.columnName]" :placeholder="'请选择' + col.columnComment" />
                                <!-- 部门选择 -->
                                <el-cascader v-else-if="col.componentType === 'relate-dept' || col.componentType === 'dept'" v-model="lc_lcform_1_form[col.columnName]" :options="lc_lcform_1_fieldOptions[col.columnName] || []" :props="{ label: 'label', value: 'id', children: 'children', emitPath: false }" :placeholder="'请选择' + col.columnComment" style="width: 100%" clearable />
                                <!-- 地图选择 -->
                                <map-select v-else-if="col.componentType === 'map'" v-model="lc_lcform_1_form[col.columnName]" :placeholder="'请选择' + col.columnComment" />
                                <!-- 默认输入框兜底 -->
                                <el-input v-else v-model="lc_lcform_1_form[col.columnName]" :placeholder="'请输入' + col.columnComment" />
                              </template>
                            </el-form-item>
                          </el-col>
                        </el-row>
                      </el-form>

                      <!-- 3. 流程审批操作面板 (仅在启用工作流且 mode === 'audit' 时可见) -->
                      <div v-if="lc_lcform_1_isWorkflowEnabled && lc_lcform_1_innerMode === 'audit'" class="audit-panel-area">
                        <el-divider content-position="left">工作流审批处理</el-divider>
                        <el-form :model="lc_lcform_1_auditForm" ref="lc_lcform_1_auditFormRef" label-width="120px" style="margin-top: 15px;">
                          <el-form-item label="审批意见" prop="message" :rules="[{ required: true, message: '请填写审批意见', trigger: 'blur' }]">
                            <el-input type="textarea" :rows="3" v-model="lc_lcform_1_auditForm.message" placeholder="请在此输入审核审批处理意见..." />
                          </el-form-item>
                          <el-form-item>
                            <div class="audit-actions">
                              <el-button type="success" icon="Check" @click="lc_lcform_1_handleAuditApprove">审批通过</el-button>
                              <el-button type="danger" icon="Close" @click="lc_lcform_1_handleAuditReject">审批驳回</el-button>
                            </div>
                          </el-form-item>
                        </el-form>
                      </div>

                      <!-- 3.5 流程审批历史记录面板 (在启用工作流且实例存在时可见) -->
                      <div v-if="lc_lcform_1_isWorkflowEnabled && lc_lcform_1_instanceId" class="audit-record-area">
                        <el-divider content-position="left">审核记录</el-divider>
                        <LcAuditRecord :instance-id="lc_lcform_1_instanceId" />
                      </div>

                      <!-- 4. 底部标准保存操作按钮 -->
                      <div v-if="!lc_lcform_1_isReadOnly" class="form-footer-actions">
                        <el-button type="primary" :loading="lc_lcform_1_submitLoading" @click="lc_lcform_1_handleSubmit">保存</el-button>
                        <el-button @click="lc_lcform_1_handleCancel">取消</el-button>
                      </div>
                      <div v-else-if="lc_lcform_1_innerMode === 'detail' || lc_lcform_1_innerMode === 'view'" class="form-footer-actions">
                        <el-button type="primary" icon="Edit" @click="lc_lcform_1_handleSwitchToEdit">修改</el-button>
                        <el-button @click="lc_lcform_1_handleCancel">返回</el-button>
                      </div>
                    </div>
                  </div>
                </div>
              </template>
              <div v-else class="relate-list-wrapper animate-fade-in">
                <div ref="lc_lclist_1" class="lc_lclist-wrapper lc_lclist_1-wrapper">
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
                          <!-- A. 表格布局模式 -->
                          <el-table
                            v-if="lc_lclist_1_prop_viewType === 'table'"
                            :data="lc_lclist_1_dataList"
                            @selection-change="lc_lclist_1_handleSelectionChange"
                            @row-click="lc_lclist_1_handleRowClick"
                            style="width: 100%"
                            border
                            :scroll="{ x: 'max-content' }"
                          >
                            <el-table-column type="selection" width="55" align="center" fixed="left" />

                            <!-- 动态生成字段列 -->
                            <el-table-column
                              v-for="col in (lc_lclist_1_prop_layoutMode === 'compact' ? lc_lclist_1_listColumns.slice(0, 2) : lc_lclist_1_listColumns)"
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
                                  <span v-if="col.columnName === (lc_lclist_1_prop_layoutMode === 'compact' ? lc_lclist_1_listColumns.slice(0, 2)[0]?.columnName : lc_lclist_1_listColumns[0]?.columnName)">
                                    <el-button link type="primary" @click.stop="lc_lclist_1_handleView(scope.row)" style="padding: 0; height: auto;">
                                      <span v-if="lc_lclist_1_isOptionsField(col)">
                                        {{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions[col.columnName], scope.row[col.columnName]) }}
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
                                      :src="lc_lclist_1_getImgPreviewUrl(scope.row[col.columnName])"
                                      :preview-src-list="[lc_lclist_1_getImgPreviewUrl(scope.row[col.columnName])]"
                                      preview-teleported
                                    />
                                    <span v-else>-</span>
                                  </span>
                                  <!-- 附件类型渲染 -->
                                  <span v-else-if="col.componentType === 'upload' || col.componentType === 'file' || col.componentType === 'upload-file'">
                                    <file-upload :modelValue="scope.row[col.columnName]" :disabled="true" />
                                  </span>
                                  <!-- 下拉/单选选项类翻译渲染 -->
                                  <span v-else-if="lc_lclist_1_isOptionsField(col)">
                                    {{ lc_lclist_1_getLabel(lc_lclist_1_fieldOptions[col.columnName], scope.row[col.columnName]) }}
                                  </span>
                                  <!-- 普通文本展示 -->
                                  <span v-else>{{ scope.row[col.columnName] !== undefined && scope.row[col.columnName] !== null ? scope.row[col.columnName] : '-' }}</span>
                                </slot>
                              </template>
                            </el-table-column>

                            <!-- 表格行操作列 -->
                            <el-table-column
                              v-if="lc_lclist_1_hasOperation"
                              label="操作"
                              align="center"
                              class-name="small-padding fixed-width"
                              :width="lc_lclist_1_operationColumnWidth"
                              fixed="right"
                            >
                              <template #default="scope">
                                <slot name="operation" :row="scope.row">
                                  <!-- 动态渲染行操作按钮 -->
                                  <template v-for="btn in lc_lclist_1_normalizedRowButtons" :key="btn.type || btn">
                                    <el-button
                                      link
                                      :type="lc_lclist_1_getButtonType(btn.type || btn)"
                                      :icon="lc_lclist_1_getButtonIcon(btn.type || btn)"
                                      :title="btn.label || lc_lclist_1_getDefaultLabel(btn.type || btn)"
                                      @click.stop="lc_lclist_1_handleRowAction(btn.type || btn, scope.row)"
                                      v-if="lc_lclist_1_shouldShowRowButton(btn.type || btn, scope.row)"
                                    >
                                      <span v-if="lc_lclist_1_prop_layoutMode !== 'compact'">{{ btn.label || lc_lclist_1_getDefaultLabel(btn.type || btn) }}</span>
                                    </el-button>
                                  </template>
                                </slot>
                              </template>
                            </el-table-column>
                          </el-table>

                          <!-- B. 卡片网格布局模式 -->
                          <el-row v-else :gutter="20" class="card-view-list">
                            <el-col
                              v-for="row in lc_lclist_1_dataList"
                              :key="row.id"
                              :xs="lc_lclist_1_prop_layoutMode === 'compact' ? 24 : 24"
                              :sm="lc_lclist_1_prop_layoutMode === 'compact' ? 24 : 12"
                              :md="lc_lclist_1_prop_layoutMode === 'compact' ? 24 : 8"
                              :lg="lc_lclist_1_prop_layoutMode === 'compact' ? 24 : 6"
                              style="margin-bottom: 20px;"
                            >
                              <el-card shadow="hover" class="lc-card-item" :class="{ 'card-selected': lc_lclist_1_isSelected(row) }">
                                <div class="card-content-click-area" @click="lc_lclist_1_handleCardClick(row)" style="cursor: pointer;">
                                  <div class="card-header-title" style="font-weight: bold; font-size: 15px; border-bottom: 1px solid var(--el-border-color-light); padding-bottom: 8px;">
                                    {{ lc_lclist_1_listColumns.length > 0 ? (lc_lclist_1_isOptionsField(lc_lclist_1_listColumns[0]) ? lc_lclist_1_getLabel(lc_lclist_1_fieldOptions[lc_lclist_1_listColumns[0].columnName], row[lc_lclist_1_listColumns[0].columnName]) : (row[lc_lclist_1_listColumns[0].columnName] !== null ? row[lc_lclist_1_listColumns[0].columnName] : ('记录 ID: ' + row.id))) : ('记录 ID: ' + row.id) }}
                                  </div>
                                  <div class="card-fields" style="font-size: 13px; color: var(--el-text-color-regular); line-height: 1.8; margin-top: 10px;">
                                    <div v-for="col in lc_lclist_1_listColumns.slice(1, 5)" :key="col.columnName" class="card-field-line" style="margin-bottom: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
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
                      <DynamicRenderer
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
                </div>
              </div>
            </div>
          </div>
          <div v-if="!lc_lcrelateformlist_1_loading && lc_lcrelateformlist_1_fieldConfigs.length === 0" class="empty-wrapper">
            <el-empty description="暂无关联表单配置" />
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import request, { download } from '@/utils/request'
import useMetadataStore from '@/store/modules/metadata'
import DynamicRenderer from '@/components/lowCode/DynamicRenderer.vue'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import { ref, computed, onMounted, watch, nextTick, unref, reactive, getCurrentInstance, useSlots } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getLcData } from '@/api/lc/dataService'
import { getRelateFields, listBusinessColumnSimple } from '@/api/lowCode/model'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getCustomDetailPage } from '@/api/lowCode/dynamicPage'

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
const props = defineProps({
  id: {
    type: [String, Number],
    default: undefined
  }
});
const route = useRoute();
const router = useRouter();
const activeId = computed(() => props.id || route.query.id || route.params.id || null);
const reportInfo = ref({});
onMounted(async () => {
  if (!activeId.value) return;
  try {
    // 加载主表记录
    const res = await request({
      url: '/lowCode/data/lc_jcxxtbjd/' + activeId.value,
      method: 'get'
    });
    if (res.code === 200 && res.data) {
      reportInfo.value = res.data;
    }

    // 加载进度统计
    const progressRes = await getLcData('api_native_progress', {
      reportId: activeId.value
    });
    if (progressRes.code === 200 && progressRes.data) {
      const progressData = Array.isArray(progressRes.data) ? progressRes.data[0] : progressRes.data;
      if (progressData) {
        reportInfo.value = {
          ...reportInfo.value,
          ...progressData
        };
      }
    }
  } catch (error) {
    console.error('加载报送信息失败:', error);
  }
});

// --- 解包自 lc-button 实例 1 ---
const lc_lcbutton_1_prop_name = ref("导出");
const lc_lcbutton_1_prop_link = ref("/dynamic/323310373891608576/jgbsgzmh_8857_0");
const lc_lcbutton_1_prop_type = ref("primary");
const lc_lcbutton_1_prop_icon = ref("Download");
const lc_lcbutton_1_prop_plain = ref(false);
const lc_lcbutton_1_prop_round = ref(false);
const lc_lcbutton_1_prop_circle = ref(false);
const lc_lcbutton_1_prop_size = ref('');
const lc_lcbutton_1_prop_disabled = ref(false);
const lc_lcbutton_1_prop_loading = ref(false);
const lc_lcbutton_1_prop_autofocus = ref(false);
const lc_lcbutton_1_prop_nativeType = ref('button');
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
      router.push(lc_lcbutton_1_getRoutePath(lc_lcbutton_1_prop_link.value));
    }
  } else {
    // 导出当前报送全部模块数据为Excel或PDF
    handleExportAll();
  }
};

// 页面级导出全部模块数据方法
const handleExportAll = () => {
  if (!activeId.value) {
    ElMessage.warning('请先加载报送信息');
    return;
  }
  download(`/lowCode/data/lc_jcxxtbjd/export`, { id: activeId.value }, `报送数据_${Date.now()}.xlsx`, {
    method: 'get'
  });
};

// --- 解包自 lc-relate-form-list 实例 1 ---
const lc_lcrelateformlist_1_prop_tableName = ref("lc_jcxxtbjd");
const lc_lcrelateformlist_1_prop_id = computed(() => __unpackNormalizeProp("id", activeId));
const lc_lcrelateformlist_1_prop_mainId = ref(null);
const lc_lcrelateformlist_1_prop_modelValue = ref('');
const lc_lcrelateformlist_1_prop_relateFields = ref('');
const lc_lcrelateformlist_1_prop_tabPosition = ref('top');
const lc_lcrelateformlist_1_prop_tabType = ref('');
const lc_lcrelateformlist_1_prop_alwaysShowTab = ref(false);
const lc_lcrelateformlist_1_prop_displayMode = ref('tabs');
const lc_lcrelateformlist_1_prop_accordion = ref(false);
const lc_lcrelateformlist_1_prop_showListToolbar = ref(true);
const lc_lcrelateformlist_1_prop_showListOperations = ref(true);
const lc_lcrelateformlist_1_prop_listToolbarButtons = ref((() => ['add', 'edit', 'copy', 'batchDelete'])());
const lc_lcrelateformlist_1_prop_listRowButtons = ref((() => ['view', 'edit', 'delete'])());
const lc_lcrelateformlist_1_prop_viewType = ref('card');
const lc_lcrelateformlist_1_prop_customLabels = ref((() => ({}))());
const lc_lcrelateformlist_1_metadataStore = useMetadataStore();
const lc_lcrelateformlist_1_appId = computed(() => sessionStorage.getItem('App-Id'));

// 当前激活的 Tab 页签
const lc_lcrelateformlist_1_activeTab = ref('');
// 保存 Collapse 面板的激活项
const lc_lcrelateformlist_1_activeNames = ref([]);
const lc_lcrelateformlist_1_loading = ref(false);

// 保存每个相关字段在中间表中的 relateIds 数组
const lc_lcrelateformlist_1_relateIdsMap = ref({});

// 字段配置列表
const lc_lcrelateformlist_1_fieldConfigs = ref([]);

// 实际的主记录 ID，支持 props.id 和 props.mainId
const lc_lcrelateformlist_1_currentMainId = computed(() => lc_lcrelateformlist_1_prop_id.value || lc_lcrelateformlist_1_prop_mainId.value);

// 过滤计算出实际需要展示的相关字段名称数组
const lc_lcrelateformlist_1_targetFields = computed(() => {
  if (!lc_lcrelateformlist_1_prop_relateFields.value) return [];
  if (Array.isArray(lc_lcrelateformlist_1_prop_relateFields.value)) {
    return lc_lcrelateformlist_1_prop_relateFields.value.map(f => String(f).trim()).filter(Boolean);
  }
  if (typeof lc_lcrelateformlist_1_prop_relateFields.value === 'string') {
    return lc_lcrelateformlist_1_prop_relateFields.value.split(',').map(f => f.trim()).filter(Boolean);
  }
  return [];
});

// 获取对应字段下的 relateId 列表
const lc_lcrelateformlist_1_getRelateIds = fieldName => {
  return lc_lcrelateformlist_1_relateIdsMap.value[fieldName] || [];
};

// 判断是否真正一对一：配置为1且实际数据≤1条（防止 selectLimit=1 但实际数据已有多条的情况）
const lc_lcrelateformlist_1_isOneToOne = field => {
  return field.selectLimit === 1 && lc_lcrelateformlist_1_getRelateIds(field.columnName).length <= 1;
};

// 构建 LcList 新增表单所需的 extraFormData（建立子表→主表关联）
const lc_lcrelateformlist_1_extraFormDataForField = field => {
  if (!lc_lcrelateformlist_1_currentMainId.value) return {};
  return {
    _relateMainTable: lc_lcrelateformlist_1_prop_tableName.value,
    _relateMainId: lc_lcrelateformlist_1_currentMainId.value,
    _relateFieldName: field.columnName
  };
};

// 获取展示标签
const lc_lcrelateformlist_1_getFieldLabel = field => {
  const custom = lc_lcrelateformlist_1_prop_customLabels.value[field.columnName];
  if (custom) {
    if (typeof custom === 'string') return custom;
    if (typeof custom === 'object' && custom.label) return custom.label;
  }
  return field.columnComment || field.columnName;
};

// tabs 模式下统一内容区绑定的当前关联字段（不在 v-for 内，便于解包）
const lc_lcrelateformlist_1_activeField = computed(() => {
  if (!lc_lcrelateformlist_1_fieldConfigs.value.length) return null;
  const name = lc_lcrelateformlist_1_activeTab.value;
  return lc_lcrelateformlist_1_fieldConfigs.value.find(f => f.columnName === name) || lc_lcrelateformlist_1_fieldConfigs.value[0];
});
const lc_lcrelateformlist_1_activeFormId = computed(() => {
  if (!lc_lcrelateformlist_1_activeField.value) return null;
  const ids = lc_lcrelateformlist_1_getRelateIds(lc_lcrelateformlist_1_activeField.value.columnName);
  return ids.length > 0 ? ids[0] : null;
});
const lc_lcrelateformlist_1_activeFormMode = computed(() => lc_lcrelateformlist_1_activeFormId.value ? 'view' : 'add');
const lc_lcrelateformlist_1_formInstanceKey = computed(() => {
  if (!lc_lcrelateformlist_1_activeField.value) return 'form';
  return `form_${lc_lcrelateformlist_1_activeField.value.columnName}_${lc_lcrelateformlist_1_activeFormMode.value}_${lc_lcrelateformlist_1_activeFormId.value ?? 'new'}`;
});

// 1. 初始化，加载字段配置
async function lc_lcrelateformlist_1_initConfigs() {
  lc_lcrelateformlist_1_loading.value = true;
  let configs = [];
  try {
    const res = await getRelateFields(lc_lcrelateformlist_1_prop_tableName.value);
    if (res.code === 200 && res.data) {
      const allRelateColumns = Array.isArray(res.data) ? res.data : [];
      const relateColumns = lc_lcrelateformlist_1_targetFields.value.length > 0 ? allRelateColumns.filter(c => lc_lcrelateformlist_1_targetFields.value.includes(c.columnName)) : allRelateColumns;

      // 按 sortOrder 排序
      relateColumns.sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0));
      for (const col of relateColumns) {
        const cacheKey = `${lc_lcrelateformlist_1_appId.value || 'master'}:${lc_lcrelateformlist_1_prop_tableName.value}:${col.columnName}`;

        // 将后端一并带回的详细关联配置注入本地缓存中，消解接下来以及子组件调用的网络请求
        if (col.fieldConfig) {
          lc_lcrelateformlist_1_metadataStore.configCache.set(cacheKey, col.fieldConfig);
        }

        // 将子物理表关联列定义一并注入 columnsCache，彻底消解 LcList 挂载时的 businessSimple 网络请求
        if (col.relate && col.subColumns && col.subColumns.length > 0) {
          lc_lcrelateformlist_1_metadataStore.columnsCache.set(col.relate, col.subColumns);
        }

        // 优化：直接从已带回的属性或缓存中同步获取，避免在 for 循环中使用 await 产生的微任务挂起开销
        const config = col.fieldConfig || lc_lcrelateformlist_1_metadataStore.configCache.get(cacheKey);
        const finalCol = config ? {
          ...config,
          ...col
        } : col;

        // 使用后端返回已装配好的子表字段定义
        if (!finalCol.subColumns) {
          finalCol.subColumns = col.subColumns || [];
        }
        configs.push(finalCol);
      }
    }
  } catch (e) {
    console.error(`加载表 [${lc_lcrelateformlist_1_prop_tableName.value}] 的相关字段定义失败:`, e);
  }
  lc_lcrelateformlist_1_fieldConfigs.value = configs;
  nextTick(() => {
    if (configs.length > 0) {
      const hasActiveTab = configs.some(c => c.columnName === lc_lcrelateformlist_1_activeTab.value);
      if (!hasActiveTab) {
        lc_lcrelateformlist_1_activeTab.value = configs[0].columnName;
      }
      // 初始化 collapse 激活面板
      if (lc_lcrelateformlist_1_prop_accordion.value) {
        lc_lcrelateformlist_1_activeNames.value = configs[0].columnName;
      } else {
        lc_lcrelateformlist_1_activeNames.value = [configs[0].columnName];
      }
    } else {
      lc_lcrelateformlist_1_activeTab.value = '';
      lc_lcrelateformlist_1_activeNames.value = lc_lcrelateformlist_1_prop_accordion.value ? '' : [];
    }
  });

  // 加载数据
  if (configs.length > 0) {
    if (lc_lcrelateformlist_1_currentMainId.value) {
      await lc_lcrelateformlist_1_loadRelationsBatch(configs.map(c => c.columnName));
    } else {
      for (const config of configs) {
        await lc_lcrelateformlist_1_loadRelations(config.columnName);
      }
    }
  }
  lc_lcrelateformlist_1_loading.value = false;
}

// 2. 加载指定字段的关联数据 IDs
async function lc_lcrelateformlist_1_loadRelations(fieldName) {
  if (lc_lcrelateformlist_1_currentMainId.value) {
    // A. 修改模式下，从中间表接口加载数据
    try {
      const res = await request({
        url: `/lowCode/data/${lc_lcrelateformlist_1_prop_tableName.value}/${lc_lcrelateformlist_1_currentMainId.value}/relations/${fieldName}`,
        method: 'get'
      });
      if (res.code === 200 && res.data) {
        lc_lcrelateformlist_1_relateIdsMap.value[fieldName] = res.data.map(item => item.relateId);
      } else {
        lc_lcrelateformlist_1_relateIdsMap.value[fieldName] = [];
      }
    } catch (e) {
      console.error(`请求字段 [${fieldName}] 关系数据异常:`, e);
      lc_lcrelateformlist_1_relateIdsMap.value[fieldName] = [];
    }
  } else {
    // B. 新增模式下，直接获取 modelValue
    let val = lc_lcrelateformlist_1_prop_modelValue.value;
    let ids = [];
    if (Array.isArray(val)) {
      ids = val.map(item => typeof item === 'object' && item !== null ? item.id : item);
    } else if (typeof val === 'string' && val.length > 0) {
      ids = val.split(',').map(s => s.trim()).filter(Boolean);
    } else if (val !== null && val !== undefined && val !== '') {
      ids = [val];
    }
    lc_lcrelateformlist_1_relateIdsMap.value[fieldName] = ids.map(id => {
      if (typeof id === 'string' && id.includes(':')) {
        return Number(id.split(':')[1]);
      }
      return Number(id);
    });
  }
}

// 2.1 批量加载指定字段的关联数据 IDs
async function lc_lcrelateformlist_1_loadRelationsBatch(fieldNames) {
  if (!lc_lcrelateformlist_1_currentMainId.value || !fieldNames || fieldNames.length === 0) return;
  try {
    const res = await request({
      url: `/lowCode/data/${lc_lcrelateformlist_1_prop_tableName.value}/${lc_lcrelateformlist_1_currentMainId.value}/relations/batch`,
      method: 'get',
      params: {
        fieldNames: fieldNames.join(',')
      }
    });
    if (res.code === 200 && res.data) {
      fieldNames.forEach(fieldName => {
        const relations = res.data[fieldName] || [];
        lc_lcrelateformlist_1_relateIdsMap.value[fieldName] = relations.map(item => item.relateId);
      });
    } else {
      fieldNames.forEach(fieldName => {
        lc_lcrelateformlist_1_relateIdsMap.value[fieldName] = [];
      });
    }
  } catch (e) {
    console.error(`批量请求关系数据异常:`, e);
    fieldNames.forEach(fieldName => {
      lc_lcrelateformlist_1_relateIdsMap.value[fieldName] = [];
    });
  }
}

// 监听主ID和字段配置变化，重新加载数据
watch(() => lc_lcrelateformlist_1_currentMainId.value, () => {
  if (lc_lcrelateformlist_1_fieldConfigs.value.length > 0) {
    if (lc_lcrelateformlist_1_currentMainId.value) {
      lc_lcrelateformlist_1_loadRelationsBatch(lc_lcrelateformlist_1_fieldConfigs.value.map(config => config.columnName));
    } else {
      lc_lcrelateformlist_1_fieldConfigs.value.forEach(config => {
        lc_lcrelateformlist_1_loadRelations(config.columnName);
      });
    }

    // 切换主 ID 时，重置并强行默认激活第一个，并在 nextTick 后执行以确保匹配成功
    nextTick(() => {
      lc_lcrelateformlist_1_activeTab.value = lc_lcrelateformlist_1_fieldConfigs.value[0].columnName;
      if (lc_lcrelateformlist_1_prop_accordion.value) {
        lc_lcrelateformlist_1_activeNames.value = lc_lcrelateformlist_1_fieldConfigs.value[0].columnName;
      } else {
        lc_lcrelateformlist_1_activeNames.value = [lc_lcrelateformlist_1_fieldConfigs.value[0].columnName];
      }
    });
  }
});
onMounted(() => {
  lc_lcrelateformlist_1_initConfigs();
});

// --- 解包自 lc-form 实例 1 ---
const lc_lcform_1_prop_tableName = computed(() => __unpackNormalizeProp("tableName", lc_lcrelateformlist_1_activeField.value?.relate))
const lc_lcform_1_prop_id = computed(() => __unpackNormalizeProp("id", lc_lcrelateformlist_1_activeFormId.value))
const lc_lcform_1_prop_mode = computed(() => __unpackNormalizeProp("mode", lc_lcrelateformlist_1_activeFormMode.value))
const lc_lcform_1_prop_layoutMode = ref("compact")
const lc_lcform_1_prop_extraData = computed(() => __unpackNormalizeProp("extraData", (typeof (lc_lcrelateformlist_1_extraFormDataForField(lc_lcrelateformlist_1_activeField.value)) !== 'undefined' && (lc_lcrelateformlist_1_extraFormDataForField(lc_lcrelateformlist_1_activeField.value)) != null ? (lc_lcrelateformlist_1_extraFormDataForField(lc_lcrelateformlist_1_activeField.value)) : {})))
function lc_lcform_1_safeJsonParse(str) {
  if (!str) return [];
  try {
    const trimmed = str.trim();
    if (trimmed.startsWith('[') || trimmed.startsWith('{')) {
      const processedStr = trimmed.replace(/:\s*(-?\d{15,})(?=\s*[,}\]])/g, ': "$1"').replace(/([\[,]\s*)(-?\d{15,})(?=\s*[,}\]])/g, '$1"$2"');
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
const {
  proxy: lc_lcform_1_proxy
} = getCurrentInstance();
const lc_lcform_1_metadataStore = useMetadataStore();

/** 将 id prop 规范为标量（兼容误传整行 row 对象） */
function lc_lcform_1_resolveRecordId(id) {
  if (id == null || id === '') return id;
  if (typeof id === 'object') return id.id ?? id.recordId ?? null;
  return id;
}

/** 将 mode prop 规范为字符串（兼容误传 ref/对象） */
function lc_lcform_1_resolveMode(mode) {
  if (mode == null || mode === '') return 'add';
  if (typeof mode === 'object') return String(mode.mode ?? mode.value ?? 'add');
  return String(mode);
}
const lc_lcform_1_effectiveId = computed(() => lc_lcform_1_resolveRecordId(lc_lcform_1_prop_id.value));

const lc_lcform_1_route = useRoute();
const lc_lcform_1_loading = ref(false);
const lc_lcform_1_submitLoading = ref(false);
const lc_lcform_1_columns = ref([]);
const lc_lcform_1_form = reactive({});
const lc_lcform_1_formRef = ref(null);
const lc_lcform_1_auditForm = reactive({
  message: ''
});
const lc_lcform_1_auditFormRef = ref(null);
const lc_lcform_1_modelId = ref(null); // 表配置主键 ID
const lc_lcform_1_isWorkflowEnabled = ref(false);
const lc_lcform_1_instanceId = ref(null);

// 内部模式管理，初始化为属性的模式，支持就地切换编辑态
const lc_lcform_1_innerMode = ref('add');
watch(() => lc_lcform_1_prop_mode.value, newVal => {
  lc_lcform_1_innerMode.value = lc_lcform_1_resolveMode(newVal);
}, {
  immediate: true
});
const lc_lcform_1_handleSwitchToEdit = () => {
  lc_lcform_1_innerMode.value = 'edit';
};

// 上传类组件类型列表
const lc_lcform_1_UPLOAD_COMPONENTS = ['upload', 'image-upload', 'audio', 'video'];

// 是否为只读模式 (详情及审批状态为只读)
const lc_lcform_1_isReadOnly = computed(() => lc_lcform_1_innerMode.value === 'detail' || lc_lcform_1_innerMode.value === 'view' || lc_lcform_1_innerMode.value === 'audit');

// 栅格是否独占一行
const lc_lcform_1_isFullRow = col => {
  return ['textarea', 'editor', 'code-editor', 'transfer', 'input-realte', 'map', ...lc_lcform_1_UPLOAD_COMPONENTS].includes(col.componentType);
};

// 过滤当前模式下需要展示 hometown 的字段
const lc_lcform_1_activeColumns = computed(() => {
  return lc_lcform_1_columns.value.filter(col => {
    if (lc_lcform_1_innerMode.value === 'add' || lc_lcform_1_innerMode.value === 'copy') {
      return col.isInsert === 1;
    } else if (lc_lcform_1_innerMode.value === 'edit' || lc_lcform_1_innerMode.value === 'update') {
      return col.isDetail === 1;
    } else if (lc_lcform_1_innerMode.value === 'detail' || lc_lcform_1_innerMode.value === 'view' || lc_lcform_1_innerMode.value === 'audit') {
      return col.isDetail === 1;
    }
    return true;
  });
});

// 动态生成 Element Plus 校验规则
const lc_lcform_1_rules = computed(() => {
  const r = {};
  lc_lcform_1_activeColumns.value.forEach(col => {
    const fieldRules = [];
    if (col.isRequired == 1 || col.isRequired === true) {
      const type = ['select', 'cascader', 'tree-select', 'radio', 'checkbox', 'transfer', 'date', 'datetime', 'date-picker', 'time-picker', 'time-select', 'input-relate', 'relate-user', 'relate-dept', 'dept'].includes(col.componentType) ? 'change' : 'blur';
      fieldRules.push({
        required: true,
        message: `请输入/选择 ${col.columnComment}`,
        trigger: type
      });
    }
    if (col.minLength) {
      fieldRules.push({
        min: col.minLength,
        message: `最小长度不能低于 ${col.minLength} 位`,
        trigger: 'blur'
      });
    }
    if (col.maxLength) {
      fieldRules.push({
        max: col.maxLength,
        message: `最大长度不能超过 ${col.maxLength} 位`,
        trigger: 'blur'
      });
    }
    if (fieldRules.length > 0) {
      r[col.columnName] = fieldRules;
    }
  });
  return r;
});

// 下拉等备选项存储对象
const lc_lcform_1_fieldOptions = reactive({});

// 判断是否是具有备选项 of 列
const lc_lcform_1_isOptionsField = col => {
  return ['select', 'options', 'cascader', 'tree-select', 'radio', 'checkbox-group', 'transfer', 'relate-dept', 'dept'].includes(col.componentType);
};

// 选项值翻译匹配逻辑
const lc_lcform_1_getLabel = (options, value) => {
  if (!options || options.length === 0 || value === undefined || value === null || value === '') return value;
  let valArr = value;
  if (typeof value === 'string' && value.startsWith('[') && value.endsWith(']')) {
    try {
      valArr = lc_lcform_1_safeJsonParse(value);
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

// 文件和图片上传 Action 地址
const lc_lcform_1_getUploadAction = () => `/lowCode/file/upload/${lc_lcform_1_prop_tableName.value}`;

// 加载模型元数据及其对应的选项列表
const lc_lcform_1_loadModelColumns = async () => {
  lc_lcform_1_loading.value = true;
  try {
    const columnsData = await lc_lcform_1_metadataStore.getBusinessColumns(lc_lcform_1_prop_tableName.value);
    if (columnsData) {
      // 依 sortOrder 排序
      const list = Array.isArray(columnsData) ? columnsData : columnsData.records || [];
      lc_lcform_1_columns.value = list.sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0));

      // 遍历加载选项
      for (const col of lc_lcform_1_columns.value) {
        if (lc_lcform_1_isOptionsField(col)) {
          await lc_lcform_1_loadFieldOptions(col);
        }
      }
    }
  } catch (e) {
    console.error('加载低代码元数据失败:', e);
  } finally {
    lc_lcform_1_loading.value = false;
  }
};

// 加载指定字段的下拉备选项
const lc_lcform_1_loadFieldOptions = async col => {
  // 1. 本地硬编码 options JSON
  if (col.options) {
    try {
      const parsed = JSON.parse(col.options);
      if (Array.isArray(parsed)) {
        lc_lcform_1_fieldOptions[col.columnName] = parsed;
        return;
      }
    } catch (e) {
      // 兼容逗号分割格式 (如 "0:否,1:是" 或是 "0,1")
      const opts = col.options.split(',').map(item => {
        const parts = item.split(':');
        return {
          id: parts[0],
          name: parts[1] || parts[0]
        };
      });
      lc_lcform_1_fieldOptions[col.columnName] = opts;
      return;
    }
  }

  // 2. 部门树接口
  if (col.componentType === 'relate-dept' || col.componentType === 'dept') {
    try {
      const res = await request({
        url: '/system/user/deptTree',
        method: 'get'
      });
      if (res.code === 200 && res.data) {
        lc_lcform_1_fieldOptions[col.columnName] = res.data;
      }
    } catch (e) {
      console.error('加载部门树失败:', e);
    }
    return;
  }

  // 3. 远程树分类接口 (统一标准接口格式)
  try {
    const res = await request({
      url: '/system/categoryTree/tree',
      method: 'get',
      params: {
        categoryType: `${lc_lcform_1_prop_tableName.value}_${col.columnName}`
      }
    });
    if (res.code === 200 && res.data) {
      // 非树形结构取 children，如果是树形级联展示则保留完整根
      const data = res.data;
      if (['select', 'radio', 'checkbox', 'checkbox-group', 'transfer'].includes(col.componentType)) {
        lc_lcform_1_fieldOptions[col.columnName] = data && data.length > 0 && data[0].children ? data[0].children : data || [];
      } else {
        lc_lcform_1_fieldOptions[col.columnName] = data || [];
      }
    }
  } catch (e) {
    console.error(`加载字段 ${col.columnName} 下拉树失败:`, e);
  }
};

// 异步加载单条业务记录数据
const lc_lcform_1_loadRecordData = async () => {
  // 清空表单旧数据，避免切换或新增时数据残留
  Object.keys(lc_lcform_1_form).forEach(key => delete lc_lcform_1_form[key]);
  if (!lc_lcform_1_effectiveId.value || lc_lcform_1_innerMode.value === 'add') return;
  lc_lcform_1_loading.value = true;
  try {
    const res = await request({
      url: `/lowCode/data/${lc_lcform_1_prop_tableName.value}/${lc_lcform_1_effectiveId.value}`,
      method: 'get'
    });
    if (res.code === 200 && res.data) {
      const row = res.data;

      // 处理上传组件的 JSON 数据转换 (将 JSON 字符串还原为组件所需的数组)
      lc_lcform_1_columns.value.forEach(col => {
        if (lc_lcform_1_UPLOAD_COMPONENTS.includes(col.componentType)) {
          if (row[col.columnName] && typeof row[col.columnName] === 'string') {
            try {
              row[col.columnName] = lc_lcform_1_safeJsonParse(row[col.columnName]);
            } catch (e) {
              row[col.columnName] = [];
            }
          } else if (!row[col.columnName]) {
            row[col.columnName] = [];
          }
        }
      });
      Object.assign(lc_lcform_1_form, row);

      // 复制模式清除主键
      if (lc_lcform_1_innerMode.value === 'copy') {
        if (lc_lcform_1_form.id) delete lc_lcform_1_form.id;
      }
    }
  } catch (e) {
    console.error('加载业务详情数据失败:', e);
  } finally {
    lc_lcform_1_loading.value = false;
  }
};

// 加载当前表主键配置 ID 及工作流启用状态
const lc_lcform_1_loadModelTableInfo = async () => {
  try {
    const res = await request({
      url: '/api/lc/model/table/page',
      method: 'get',
      params: {
        tableName: lc_lcform_1_prop_tableName.value
      }
    });
    if (res.code === 200 && res.data) {
      const rows = res.data.rows || res.data.records || [];
      if (rows.length > 0) {
        lc_lcform_1_modelId.value = rows[0].id;
        lc_lcform_1_isWorkflowEnabled.value = rows[0].isWorkflowEnabled === '1';
      } else {
        lc_lcform_1_modelId.value = null;
        lc_lcform_1_isWorkflowEnabled.value = false;
      }
    }
  } catch (e) {
    console.error('查询模型表配置失败:', e);
  }
};

// 加载工作流实例 ID
const lc_lcform_1_loadInstanceId = async () => {
  if (!lc_lcform_1_effectiveId.value || !lc_lcform_1_isWorkflowEnabled.value || lc_lcform_1_innerMode.value === 'add') {
    lc_lcform_1_instanceId.value = null;
    return;
  }
  if (lc_lcform_1_innerMode.value === 'audit' && lc_lcform_1_route.query?.instanceId) {
    lc_lcform_1_instanceId.value = lc_lcform_1_route.query.instanceId;
    return;
  }
  try {
    const res = await request({
      url: '/api/lc/flow/instanceId',
      method: 'get',
      params: {
        tableName: lc_lcform_1_prop_tableName.value,
        recordId: lc_lcform_1_effectiveId.value
      }
    });
    if (res.code === 200 && res.data) {
      lc_lcform_1_instanceId.value = res.data;
    } else {
      lc_lcform_1_instanceId.value = null;
    }
  } catch (e) {
    console.error('获取工作流实例 ID 失败:', e);
    lc_lcform_1_instanceId.value = null;
  }
};

// 提交保存操作
const lc_lcform_1_handleSubmit = async () => {
  if (!lc_lcform_1_formRef.value) return;
  await lc_lcform_1_formRef.value.validate(async valid => {
    if (!valid) return;
    lc_lcform_1_submitLoading.value = true;
    try {
      // 浅拷贝 form 数据，避免序列化上传组件字段时直接修改表单绑定数据影响视图
      const postData = {
        ...lc_lcform_1_form,
        ...lc_lcform_1_prop_extraData.value
      };

      // 上传字段转换回 JSON 字符串
      lc_lcform_1_columns.value.forEach(col => {
        if (lc_lcform_1_UPLOAD_COMPONENTS.includes(col.componentType)) {
          if (Array.isArray(postData[col.columnName])) {
            postData[col.columnName] = JSON.stringify(postData[col.columnName]);
          }
        }
      });
      let res;
      if (lc_lcform_1_innerMode.value === 'add' || lc_lcform_1_innerMode.value === 'copy') {
        res = await request({
          url: `/lowCode/data/${lc_lcform_1_prop_tableName.value}`,
          method: 'post',
          data: postData
        });
      } else if (lc_lcform_1_innerMode.value === 'edit' || lc_lcform_1_innerMode.value === 'update') {
        res = await request({
          url: `/lowCode/data/${lc_lcform_1_prop_tableName.value}/${lc_lcform_1_effectiveId.value}`,
          method: 'put',
          data: postData
        });
      }
      if (res && res.code === 200) {
        ElMessage.success('保存成功');
        // 保存成功后刷新关联列表数据
        if (lc_lcrelateformlist_1_activeField.value) {
          await lc_lcrelateformlist_1_loadRelations(lc_lcrelateformlist_1_activeField.value.columnName);
        }
      }
    } catch (e) {
      console.error('表单提交失败:', e);
    } finally {
      lc_lcform_1_submitLoading.value = false;
    }
  });
};

// 取消操作
const lc_lcform_1_handleCancel = () => {
  // 检查是否在 dialog 或 drawer 中被引用
  const wrapperEl = document.querySelector('.lc_lcform_1-wrapper');
  const dialogEl = wrapperEl?.closest('.el-dialog');
  const drawerEl = wrapperEl?.closest('.el-drawer');
  if (dialogEl) {
    // 模拟点击 Element Plus 默认 Dialog 关闭按钮
    const closeBtn = dialogEl.querySelector('.el-dialog__headerbtn');
    if (closeBtn) {
      closeBtn.click();
    }
  } else if (drawerEl) {
    // 模拟点击 Element Plus 默认 Drawer 关闭按钮
    const closeBtn = drawerEl.querySelector('.el-drawer__close-btn');
    if (closeBtn) {
      closeBtn.click();
    }
  } else {
    // 独立路由模式下，关闭当前标签页/路由
    if (lc_lcform_1_proxy?.$tab) {
      lc_lcform_1_proxy.$tab.closePage(lc_lcform_1_route);
    } else {
      window.history.back();
    }
  }
};

// 审批同意
const lc_lcform_1_handleAuditApprove = async () => {
  if (!lc_lcform_1_auditFormRef.value) return;
  await lc_lcform_1_auditFormRef.value.validate(async valid => {
    if (!valid) return;
    lc_lcform_1_loading.value = true;
    try {
      const res = await request({
        url: '/api/lc/flow/approve',
        method: 'post',
        data: {
          taskId: lc_lcform_1_route.query?.taskId,
          modelId: lc_lcform_1_modelId.value,
          recordId: lc_lcform_1_effectiveId.value,
          message: lc_lcform_1_auditForm.message,
          data: {}
        }
      });
      if (res.code === 200) {
        ElMessage.success('审批通过成功');
        // 审批成功后刷新关联列表数据
        if (lc_lcrelateformlist_1_activeField.value) {
          await lc_lcrelateformlist_1_loadRelations(lc_lcrelateformlist_1_activeField.value.columnName);
        }
      }
    } catch (e) {
      console.error('审批通过失败:', e);
    } finally {
      lc_lcform_1_loading.value = false;
    }
  });
};

// 审批驳回
const lc_lcform_1_handleAuditReject = async () => {
  if (!lc_lcform_1_auditFormRef.value) return;
  await lc_lcform_1_auditFormRef.value.validate(async valid => {
    if (!valid) return;
    lc_lcform_1_loading.value = true;
    try {
      const res = await request({
        url: '/api/lc/flow/reject',
        method: 'post',
        data: {
          taskId: lc_lcform_1_route.query?.taskId,
          modelId: lc_lcform_1_modelId.value,
          recordId: lc_lcform_1_effectiveId.value,
          message: lc_lcform_1_auditForm.message
        }
      });
      if (res.code === 200) {
        ElMessage.success('审批驳回成功');
        // 审批驳回后刷新关联列表数据
        if (lc_lcrelateformlist_1_activeField.value) {
          await lc_lcrelateformlist_1_loadRelations(lc_lcrelateformlist_1_activeField.value.columnName);
        }
      }
    } catch (e) {
      console.error('审批驳回失败:', e);
    } finally {
      lc_lcform_1_loading.value = false;
    }
  });
};

// 初始化加载
onMounted(async () => {
  await lc_lcform_1_loadModelColumns();
  await lc_lcform_1_loadModelTableInfo();
  await lc_lcform_1_loadRecordData();
  await lc_lcform_1_loadInstanceId();
});

// 监听 ID、模式或表名变化
watch(() => [lc_lcform_1_effectiveId.value, lc_lcform_1_prop_mode.value, lc_lcform_1_prop_tableName.value], async (newVal, oldVal) => {
  // 如果表名变化，需要重新加载模型列
  const [newId, newMode, newTableName] = newVal;
  const [oldId, oldMode, oldTableName] = oldVal || [];
  if (newTableName !== oldTableName || lc_lcform_1_columns.value.length === 0) {
    await lc_lcform_1_loadModelColumns();
    await lc_lcform_1_loadModelTableInfo();
  }
  await lc_lcform_1_loadRecordData();
  await lc_lcform_1_loadInstanceId();
}, {
  immediate: false
});

// --- 解包自 lc-list 实例 1 ---
const lc_lclist_1_prop_tableName = computed(() => __unpackNormalizeProp("tableName", lc_lcrelateformlist_1_activeField.value?.relate))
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
const lc_lclist_1_prop_customColumns = computed(() => __unpackNormalizeProp("customColumns", lc_lcrelateformlist_1_activeField.value?.subColumns ? lc_lcrelateformlist_1_activeField.value.subColumns.filter(c => c.isList === 1) : null))
const lc_lclist_1_prop_customQueryColumns = ref((() => null)())
const lc_lclist_1_prop_labelsMap = ref((() => ({}))())
const lc_lclist_1_prop_viewType = computed(() => __unpackNormalizeProp("viewType", lc_lcrelateformlist_1_prop_viewType.value))
const lc_lclist_1_prop_showOperations = computed(() => __unpackNormalizeProp("showOperations", lc_lcrelateformlist_1_prop_showListOperations.value))
const lc_lclist_1_prop_defaultQueryParams = computed(() => __unpackNormalizeProp("defaultQueryParams", {
  relateMainTable: lc_lcrelateformlist_1_prop_tableName.value,
  relateMainId: lc_lcrelateformlist_1_currentMainId.value,
  relateFieldName: lc_lcrelateformlist_1_activeField.value?.columnName
}))
const lc_lclist_1_prop_toolbarButtons = computed(() => __unpackNormalizeProp("toolbarButtons", lc_lcrelateformlist_1_prop_listToolbarButtons.value))
const lc_lclist_1_prop_showAdvanced = ref(true)
const lc_lclist_1_prop_rowButtons = computed(() => __unpackNormalizeProp("rowButtons", lc_lcrelateformlist_1_prop_listRowButtons.value))
const lc_lclist_1_prop_showSearch = ref(true)
const lc_lclist_1_prop_showToolbar = computed(() => __unpackNormalizeProp("showToolbar", lc_lcrelateformlist_1_prop_showListToolbar.value))
const lc_lclist_1_prop_showPagination = computed(() => __unpackNormalizeProp("showPagination", lc_lcrelateformlist_1_getRelateIds(lc_lcrelateformlist_1_activeField.value?.columnName).length > 10))
const lc_lclist_1_prop_pageSize = ref(10)
const lc_lclist_1_prop_layoutMode = ref("compact")
const lc_lclist_1_prop_extraFormData = computed(() => __unpackNormalizeProp("extraFormData", lc_lcrelateformlist_1_extraFormDataForField(lc_lcrelateformlist_1_activeField.value)))
const lc_lclist_1_customDetailRoutePath = ref('');
const lc_lclist_1_metadataStore = useMetadataStore();
const lc_lclist_1_slots = useSlots();
const lc_lclist_1_hasOperation = computed(() => lc_lclist_1_prop_showOperations.value || !!lc_lclist_1_slots.operation);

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
const lc_lclist_1_queryColumns = ref([]);
// 筛选出可在列表 (isList === 1) 中呈现的字段
const lc_lclist_1_listColumns = ref([]);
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
      break;
  }
};

// 根据按钮数量动态计算操作列宽度
const lc_lclist_1_operationColumnWidth = computed(() => {
  const buttonCount = lc_lclist_1_getButtonTypes(lc_lclist_1_normalizedRowButtons).length;
  if (lc_lclist_1_prop_layoutMode.value === 'compact') {
    // 紧凑模式下如果只有图标，每个按钮只需要大约 32px，再加上一些边距
    return Math.max(70, buttonCount * 32 + 10);
  }
  // 每个按钮大概需要 60px 宽度，再加上一些边距
  return Math.max(120, buttonCount * 60 + 20); // 最小 120px
});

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
  // 刷新关联列表数据
  if (lc_lcrelateformlist_1_activeField.value) {
    await lc_lcrelateformlist_1_loadRelations(lc_lcrelateformlist_1_activeField.value.columnName);
  }
  lc_lclist_1_getList();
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

// 请求数据列表数据
const lc_lclist_1_getList = async () => {
  lc_lclist_1_loading.value = true;
  try {
    const searchParams = {
      ...lc_lclist_1_queryParams,
      ...lc_lclist_1_prop_defaultQueryParams.value
    };

    // A. 数据服务接口模式
    if (lc_lclist_1_prop_serviceCode.value) {
      const payload = {
        page: lc_lclist_1_queryParams.pageNum,
        perPage: lc_lclist_1_queryParams.pageSize,
        ...searchParams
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
        params: searchParams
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
};

// 表格行点击事件
const lc_lclist_1_handleRowClick = (row) => {
  // 行点击事件处理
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
};

// 触发查询
const lc_lclist_1_handleQuery = () => {
  lc_lclist_1_queryParams.pageNum = 1;
  lc_lclist_1_getList();
};

// 重置查询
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
  const searchParams = {
    ...lc_lclist_1_queryParams,
    ...(lc_lclist_1_prop_defaultQueryParams.value || {})
  };
  download(`/lowCode/data/${actionTable}/export`, searchParams, `列表_${Date.now()}.xlsx`, {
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
    ElMessage.warning('请勾选处于"待提交"状态的数据');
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
    ElMessage.warning('请勾选处于"审核中"状态的数据');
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
</script>

<style scoped>
.jgbsgzt-page {
  height: calc(100vh - 84px);
  display: flex;
  flex-direction: column;
  overflow: hidden;
  background: #f5f7fa;
}

.header-bar {
  height: 80px;
  background: #fff;
  border-bottom: 1px solid #e4e7ed;
  display: flex;
  align-items: center;
  padding: 0 20px;
  flex-shrink: 0;
}

.header-left {
  flex: 1;
  overflow: hidden;
}

.header-left :deep(.el-descriptions) {
  --el-descriptions-item-bordered-label-background: #fafafa;
}

.header-left :deep(.el-descriptions__body) {
  display: flex;
  flex-wrap: wrap;
}

.header-left :deep(.el-descriptions__cell) {
  padding: 4px 8px;
}

.bold-text {
  font-weight: 700;
  font-size: 14px;
}

.header-right {
  width: 120px;
  display: flex;
  justify-content: flex-end;
  flex-shrink: 0;
}

.main-area {
  flex: 1;
  overflow: hidden;
  padding: 0;
}

.main-area :deep(.lc-relate-form-list-container) {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.main-area :deep(.el-tabs) {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.main-area :deep(.el-tabs__content) {
  flex: 1;
  overflow-y: auto;
}

/* --- 解包自 lc-lcbutton 类型 --- */
.lc_lcbutton-wrapper .lc-button {
  transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);
}
.lc_lcbutton-wrapper .lc-button:hover:not(.is-disabled):not(.is-loading) {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.12);
}

/* --- 解包自 lc-lcrelateformlist 类型 --- */
.lc_lcrelateformlist-wrapper {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
}

.lc_lcrelateformlist-wrapper > .lc-relate-form-list-container {
  flex: 1;
  min-height: 0;
}

.lc_lcrelateformlist-wrapper .lc-relate-form-list-container {
  flex: 1;
  width: 100%;
  min-height: 0;
  max-height: 100%;
  padding: 10px;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
}

/* 高级选项卡样式 */
.lc_lcrelateformlist-wrapper .custom-tabs {
  padding: 0;
  display: flex;
  flex-direction: column;
  height: 100%;
  max-height: 100%;
}
.lc_lcrelateformlist-wrapper .custom-tabs.el-tabs--left,.lc_lcrelateformlist-wrapper  .custom-tabs.el-tabs--right {
  flex-direction: row;
}
.lc_lcrelateformlist-wrapper .custom-tabs {
  /**
   * 顶部 Tabs 数量过多时，避免标题被裁剪“消失”：
   * - top 模式启用横向滚动
   * - left/right 仍走下面的竖向滚动规则
   */
}
.lc_lcrelateformlist-wrapper .custom-tabs:not(.is-left):not(.is-right) :deep(.el-tabs__nav-wrap) {
  overflow-x: auto;
  overflow-y: hidden;
}
.lc_lcrelateformlist-wrapper .custom-tabs:not(.is-left):not(.is-right) :deep(.el-tabs__nav-scroll) {
  overflow: visible;
}
.lc_lcrelateformlist-wrapper .custom-tabs:not(.is-left):not(.is-right) :deep(.el-tabs__nav-wrap::-webkit-scrollbar) {
  height: 4px;
}
.lc_lcrelateformlist-wrapper .custom-tabs:not(.is-left):not(.is-right) :deep(.el-tabs__nav-wrap::-webkit-scrollbar-thumb) {
  background: #cbd5e1;
  border-radius: 2px;
}
.lc_lcrelateformlist-wrapper .custom-tabs :deep(.el-tabs__content) {
  flex: 1;
  overflow-y: auto;
  overflow-x: hidden;
}
.lc_lcrelateformlist-wrapper .custom-tabs:not(.el-tabs--card):not(.el-tabs--border-card) :deep(.el-tabs__header) {
  margin-bottom: 20px;
  border-bottom: 2px solid #e2e8f0;
}
.lc_lcrelateformlist-wrapper .custom-tabs :deep(.el-tabs__item) {
  font-size: 14px;
  font-weight: 500;
  color: #64748b;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}
.lc_lcrelateformlist-wrapper .custom-tabs :deep(.el-tabs__item):hover {
  color: #3182ce;
}
.lc_lcrelateformlist-wrapper .custom-tabs :deep(.el-tabs__item).is-active {
  color: #3182ce;
  font-weight: 600;
}

/* 左侧/右侧 Tab 布局 */
.lc_lcrelateformlist-wrapper .custom-tabs.is-left,.lc_lcrelateformlist-wrapper 
.custom-tabs.is-right {
  height: 100%;
  max-height: 100%;
}
.lc_lcrelateformlist-wrapper .custom-tabs.is-left:not(.el-tabs--card):not(.el-tabs--border-card) :deep(.el-tabs__header),.lc_lcrelateformlist-wrapper 
.custom-tabs.is-right:not(.el-tabs--card):not(.el-tabs--border-card) :deep(.el-tabs__header) {
  margin-bottom: 0;
  margin-right: 20px;
  border-bottom: none;
  border-right: 2px solid #e2e8f0;
  height: 100%;
}
.lc_lcrelateformlist-wrapper .custom-tabs.is-left :deep(.el-tabs__nav-wrap),.lc_lcrelateformlist-wrapper 
.custom-tabs.is-right :deep(.el-tabs__nav-wrap) {
  height: 100%;
}
.lc_lcrelateformlist-wrapper .custom-tabs.is-left :deep(.el-tabs__nav-scroll),.lc_lcrelateformlist-wrapper 
.custom-tabs.is-right :deep(.el-tabs__nav-scroll) {
  height: 100%;
  overflow-y: auto;
  overflow-x: hidden;
}
.lc_lcrelateformlist-wrapper .custom-tabs.is-left :deep(.el-tabs__nav-scroll)::-webkit-scrollbar,.lc_lcrelateformlist-wrapper 
.custom-tabs.is-right :deep(.el-tabs__nav-scroll)::-webkit-scrollbar {
  width: 4px;
}
.lc_lcrelateformlist-wrapper .custom-tabs.is-left :deep(.el-tabs__nav-scroll)::-webkit-scrollbar-thumb,.lc_lcrelateformlist-wrapper 
.custom-tabs.is-right :deep(.el-tabs__nav-scroll)::-webkit-scrollbar-thumb {
  background: #cbd5e1;
  border-radius: 2px;
}
.lc_lcrelateformlist-wrapper .custom-tabs.is-left :deep(.el-tabs__content),.lc_lcrelateformlist-wrapper 
.custom-tabs.is-right :deep(.el-tabs__content) {
  min-height: 300px;
}

/**
 * tabs 模式外层布局：
 * - top：导航在上、内容在下
 * - left/right：导航与内容左右并排，右侧内容区独立滚动
 * 避免 nav-only 拆分后内容落到下方，再被工作台 overflow:hidden 裁切。
 * 内层滚动由 .shared-relate-content 承担，勿对子组件强制 overflow:visible。
 */
.lc_lcrelateformlist-wrapper .relate-tabs-layout {
  flex: 1;
  min-height: 0;
  height: 100%;
  display: flex;
  flex-direction: column;
}
.lc_lcrelateformlist-wrapper .relate-tabs-layout.is-left,.lc_lcrelateformlist-wrapper  .relate-tabs-layout.is-right {
  flex-direction: row;
  align-items: stretch;
}

/* 仅导航页签：隐藏空 pane 内容区，真实内容在 .shared-relate-content */
.lc_lcrelateformlist-wrapper .nav-only-tabs {
  flex: 0 0 auto;
  height: auto;
}
.lc_lcrelateformlist-wrapper .nav-only-tabs :deep(.el-tabs__content) {
  display: none;
  min-height: 0;
}
.lc_lcrelateformlist-wrapper .nav-only-tabs :deep(.el-tabs__header) {
  margin-bottom: 12px;
}

.lc_lcrelateformlist-wrapper .relate-tabs-layout.is-left .nav-only-tabs,.lc_lcrelateformlist-wrapper 
.relate-tabs-layout.is-right .nav-only-tabs {
  height: 100%;
  max-height: 100%;
  align-self: stretch;
}
.lc_lcrelateformlist-wrapper .relate-tabs-layout.is-left .nav-only-tabs :deep(.el-tabs__header),.lc_lcrelateformlist-wrapper 
.relate-tabs-layout.is-right .nav-only-tabs :deep(.el-tabs__header) {
  margin-bottom: 0;
  height: 100%;
}
.lc_lcrelateformlist-wrapper .relate-tabs-layout.is-left .nav-only-tabs :deep(.el-tabs__nav-wrap),.lc_lcrelateformlist-wrapper 
.relate-tabs-layout.is-left .nav-only-tabs :deep(.el-tabs__nav-scroll),.lc_lcrelateformlist-wrapper 
.relate-tabs-layout.is-right .nav-only-tabs :deep(.el-tabs__nav-wrap),.lc_lcrelateformlist-wrapper 
.relate-tabs-layout.is-right .nav-only-tabs :deep(.el-tabs__nav-scroll) {
  height: 100%;
}

.lc_lcrelateformlist-wrapper .relate-tabs-layout.is-left .nav-only-tabs :deep(.el-tabs__header) {
  margin-right: 0;
}

.lc_lcrelateformlist-wrapper .relate-tabs-layout.is-right {
  flex-direction: row-reverse;
}
.lc_lcrelateformlist-wrapper .relate-tabs-layout.is-right .nav-only-tabs :deep(.el-tabs__header) {
  margin-left: 0;
}

/* 高级手风琴折叠面板样式 */
.lc_lcrelateformlist-wrapper .custom-collapse {
  border: none;
  background: transparent;
  flex: 1;
  height: 100%;
  min-height: 0;
  overflow-y: auto;
}
.lc_lcrelateformlist-wrapper .custom-collapse :deep(.el-collapse-item) {
  margin-bottom: 12px;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  background: #ffffff;
  overflow: visible;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.02);
}
.lc_lcrelateformlist-wrapper .custom-collapse :deep(.el-collapse-item):hover {
  border-color: #cbd5e1;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.03);
}
.lc_lcrelateformlist-wrapper .custom-collapse :deep(.el-collapse-item).is-active {
  border-color: #bee3f8;
  box-shadow: 0 4px 20px rgba(49, 130, 206, 0.05);
}
.lc_lcrelateformlist-wrapper .custom-collapse :deep(.el-collapse-item__header) {
  height: 52px;
  line-height: 52px;
  padding: 0 16px;
  font-size: 15px;
  font-weight: 600;
  color: #2d3748;
  background: #f8fafc;
  border-bottom: 1px solid transparent;
  transition: all 0.3s;
}
.lc_lcrelateformlist-wrapper .custom-collapse :deep(.el-collapse-item__header).is-active {
  background: #f0f7ff;
  color: #2b6cb0;
  border-bottom: 1px solid #ebf8ff;
}
.lc_lcrelateformlist-wrapper .custom-collapse :deep(.el-collapse-item__wrap) {
  border-bottom: none;
  background: #ffffff;
}
.lc_lcrelateformlist-wrapper .custom-collapse :deep(.el-collapse-item__content) {
  padding: 16px;
}
.lc_lcrelateformlist-wrapper .custom-collapse .collapse-item-title {
  font-weight: 600;
}

.lc_lcrelateformlist-wrapper .custom-tabs.is-right :deep(.el-tabs__header) {
  margin-right: 0;
  margin-left: 20px;
  border-right: none;
  border-left: 2px solid #e2e8f0;
}

.lc_lcrelateformlist-wrapper .tab-content-pane {
  min-height: 150px;
}

.lc_lcrelateformlist-wrapper .shared-relate-content {
  flex: 1;
  min-width: 0;
  min-height: 0;
  height: 100%;
  overflow-y: auto;
  overflow-x: hidden;
  -webkit-overflow-scrolling: touch;
}

/* compact 列表：由外层 .shared-relate-content 滚动 */
.lc_lcrelateformlist-wrapper .shared-relate-content :deep(.layout-compact .lc-list-main),.lc_lcrelateformlist-wrapper 
.relate-list-wrapper :deep(.layout-compact .lc-list-main) {
  flex: none;
  height: auto;
}
.lc_lcrelateformlist-wrapper .shared-relate-content :deep(.layout-compact .lc-list-layout),.lc_lcrelateformlist-wrapper 
.relate-list-wrapper :deep(.layout-compact .lc-list-layout) {
  height: auto;
}
.lc_lcrelateformlist-wrapper .shared-relate-content :deep(.layout-compact .lc-tree-aside),.lc_lcrelateformlist-wrapper 
.relate-list-wrapper :deep(.layout-compact .lc-tree-aside) {
  height: auto;
  max-height: 280px;
}

.lc_lcrelateformlist-wrapper .relate-single-form-wrapper {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.lc_lcrelateformlist-wrapper .relate-list-wrapper {
  border-radius: 8px;
  overflow: visible;
  border: 1px solid #e2e8f0;
  min-height: 0;
}

.lc_lcrelateformlist-wrapper .animate-fade-in {
  animation: lc_lcrelateformlist_fadeIn 0.4s ease-out;
}

@keyframes lc_lcrelateformlist_fadeIn {
  from {
    opacity: 0;
    transform: translateY(6px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}
/* 按钮渐变系列 */
.lc_lcrelateformlist-wrapper .btn-gradient-primary {
  background: linear-gradient(90deg, #3182ce, #4299e1);
  border: none;
  color: white;
  transition: all 0.3s;
}
.lc_lcrelateformlist-wrapper .btn-gradient-primary:hover {
  background: linear-gradient(90deg, #2b6cb0, #3182ce);
  box-shadow: 0 4px 12px rgba(49, 130, 206, 0.3);
  transform: translateY(-1px);
}
.lc_lcrelateformlist-wrapper .btn-gradient-primary:active {
  transform: translateY(0);
}

.lc_lcrelateformlist-wrapper .btn-gradient-success {
  background: linear-gradient(90deg, #38a169, #48bb78);
  border: none;
  color: white;
  transition: all 0.3s;
}
.lc_lcrelateformlist-wrapper .btn-gradient-success:hover {
  background: linear-gradient(90deg, #2f855a, #38a169);
  box-shadow: 0 4px 12px rgba(56, 161, 105, 0.3);
  transform: translateY(-1px);
}
.lc_lcrelateformlist-wrapper .btn-gradient-success:active {
  transform: translateY(0);
}

.lc_lcrelateformlist-wrapper .btn-gradient-danger {
  background: linear-gradient(90deg, #e53e3e, #f56565);
  border: none;
  color: white;
  transition: all 0.3s;
}
.lc_lcrelateformlist-wrapper .btn-gradient-danger:hover {
  background: linear-gradient(90deg, #c53030, #e53e3e);
  box-shadow: 0 4px 12px rgba(229, 62, 62, 0.3);
  transform: translateY(-1px);
}
.lc_lcrelateformlist-wrapper .btn-gradient-danger:active {
  transform: translateY(0);
}

/* 自定义空状态 */
.lc_lcrelateformlist-wrapper .empty-wrapper {
  padding: 40px 0;
  background: #f8fafc;
  border-radius: 12px;
  border: 2px dashed #cbd5e1;
  display: flex;
  justify-content: center;
  align-items: center;
}

.lc_lcrelateformlist-wrapper .custom-empty :deep(.el-empty__description) {
  font-size: 14px;
  color: #64748b;
  font-weight: 500;
}
.lc_lcrelateformlist-wrapper .custom-empty .empty-actions {
  display: flex;
  gap: 12px;
  margin-top: 15px;
}

/* 弹出表单弹窗 */
.lc_lcrelateformlist-wrapper .custom-form-dialog :deep(.el-dialog__header) {
  border-bottom: 1px solid #e2e8f0;
  padding-bottom: 15px;
  margin-right: 0;
}
.lc_lcrelateformlist-wrapper .custom-form-dialog .dialog-body-wrapper {
  padding: 10px 0;
}

.lc_lcrelateformlist-wrapper .pane-header-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 16px;
  background: linear-gradient(135deg, #f0f7ff, #e6f0ff);
  border-radius: 8px;
  border-left: 4px solid #3182ce;
}
.lc_lcrelateformlist-wrapper .pane-header-actions .status-badge {
  font-size: 13px;
  font-weight: 600;
  color: #2b6cb0;
  display: flex;
  align-items: center;
  gap: 6px;
}
.lc_lcrelateformlist-wrapper .pane-header-actions .status-badge .badge-icon {
  font-size: 16px;
}

.lc_lcrelateformlist-wrapper .form-container-card {
  border-radius: 10px;
  border: 1px solid #e2e8f0;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.015);
}

.lc_lcrelateformlist-wrapper .tab-label-content {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}
.lc_lcrelateformlist-wrapper .tab-label-content .tab-icon {
  font-size: 16px;
  margin-top: 1px;
}

.lc_lcrelateformlist-wrapper .collapse-title-content {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}
.lc_lcrelateformlist-wrapper .collapse-title-content .collapse-icon {
  font-size: 16px;
  color: #3182ce;
}
/* 解包外层 wrapper 参与宿主 flex 高度链，避免 Tab 内容区空白 */
.lc_lcrelateformlist-wrapper {
  flex: 1;
  min-height: 0;
  height: 100%;
  width: 100%;
  display: flex;
  flex-direction: column;
}
.lc_lcrelateformlist-wrapper > .lc-relate-form-list-container {
  flex: 1;
  min-height: 0;
}

/* --- 解包自 lc-lcform 类型 --- */
/* 基础样式 */
.lc_lcform-wrapper .lc-form-wrapper {
  width: 100%;
  padding: 10px;
  box-sizing: border-box;
}

.lc_lcform-wrapper .text-detail {
  color: var(--el-text-color-regular);
  font-size: 14px;
  word-break: break-all;
}

.lc_lcform-wrapper .editor-content-view {
  border: 1px solid var(--el-border-color-light);
  border-radius: 8px;
  padding: 12px;
  min-height: 150px;
  background: var(--el-fill-color-blank);
  width: 100%;
}

.lc_lcform-wrapper .audit-panel-area {
  margin-top: 30px;
  background: var(--el-fill-color-light);
  padding: 20px;
  border-radius: 8px;
  border: 1px dashed var(--el-border-color);
}

.lc_lcform-wrapper .audit-record-area {
  margin-top: 30px;
}

.lc_lcform-wrapper .audit-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 15px;
}

.lc_lcform-wrapper .form-footer-actions {
  margin-top: 30px;
  display: flex;
  justify-content: flex-end;
  gap: 15px;
  border-top: 1px solid var(--el-border-color-light);
  padding-top: 20px;
}

/* 紧凑模式样式 */
.lc_lcform-wrapper .layout-compact.lc-form-wrapper {
  padding: 6px;
}

.lc_lcform-wrapper .layout-compact :deep(.el-form-item) {
  margin-bottom: 14px;
}

.lc_lcform-wrapper .layout-compact :deep(.el-form-item__label) {
  font-size: 13px;
}

.lc_lcform-wrapper .layout-compact :deep(.el-button) {
  padding: 7px 12px;
  font-size: 13px;
}

.lc_lcform-wrapper .layout-compact .audit-panel-area {
  margin-top: 20px;
  padding: 14px;
}

.lc_lcform-wrapper .layout-compact .audit-record-area {
  margin-top: 20px;
}

.lc_lcform-wrapper .layout-compact .audit-actions {
  gap: 8px;
  margin-top: 10px;
}

.lc_lcform-wrapper .layout-compact .form-footer-actions {
  margin-top: 20px;
  gap: 10px;
  padding-top: 14px;
}

.lc_lcform-wrapper .layout-compact :deep(.el-row) {
  margin: 0 -8px;
}

.lc_lcform-wrapper .layout-compact :deep(.el-col) {
  padding: 0 8px;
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
  height: 100%;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  cursor: pointer;
  transition: all 0.3s ease;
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
</style>
