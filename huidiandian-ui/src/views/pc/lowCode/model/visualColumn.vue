<template>
    <div class="app-container">
        <div class="visual-header">
            <el-row :gutter="20">
                <el-col :span="12">
                    <h3 class="title">{{ modelTable.moduleName || '字段可视化维护' }}</h3>
                    <p class="subtitle">物理表名：{{ modelTable.tableName }}</p>
                </el-col>
                <el-col :span="12" class="text-right">
                    <el-button type="primary" icon="Save" @click="handleSaveAll">保存所有配置</el-button>
                    <el-button icon="Refresh" @click="getList">刷新</el-button>
                </el-col>
            </el-row>
        </div>

        <div class="visual-container">
            <!-- 左侧：组件类型调色板 -->
            <div class="left-panel">
                <div class="panel-header">
                    <el-icon class="icon"><Plus /></el-icon>
                    <span>字段类型</span>
                    <span class="count">{{ totalTypeCount }} 种</span>
                </div>
                <div class="panel-hint">拖拽类型到中间区域新建字段</div>
                <div class="type-list">
                    <template v-for="group in componentTypes" :key="group.name">
                        <div class="type-group-header">{{ group.name }}</div>
                        <div
                            v-for="type in group.items"
                            :key="type.value"
                            class="type-item"
                            draggable="true"
                            @dragstart="handleTypeDragStart($event, type)"
                            @dragend="handleDragEnd"
                        >
                            <el-icon class="type-icon"><component :is="getTypeIcon(type.label)" /></el-icon>
                            <div class="type-info">
                                <span class="type-name">{{ type.remark }}</span>
                                <span class="type-code">{{ type.label }}</span>
                            </div>
                        </div>
                    </template>
                </div>
            </div>

            <!-- 中间：全部字段 -->
            <div class="center-panel">
                <div class="panel-header">
                    <el-icon class="icon"><Grid /></el-icon>
                    <span>全部字段</span>
                    <span class="count">{{ fields.length }} 个</span>
                </div>
                <div
                    ref="dropZoneRef"
                    class="drop-zone"
                    @dragover.prevent="handleDragOver"
                    @drop="handleDrop"
                >
                    <div v-if="fields.length === 0" class="empty-hint">
                        <el-icon class="empty-icon"><Plus /></el-icon>
                        <p>从左侧拖拽字段类型到此处新建字段</p>
                    </div>
                    <el-row :gutter="20" v-else>
                        <el-col
                            v-for="(field, index) in fields"
                            :key="field.id || field._tempId"
                            :span="field.span || getDefaultSpan(field.componentType)"
                        >
                            <div
                                class="field-card"
                                :class="[
                                    activeField && fieldEquals(activeField, field) ? 'is-active' : '',
                                    dropTargetIndex === index ? 'is-drag-over' : ''
                                ]"
                                draggable="true"
                                @dragstart="handleFieldDragStart($event, index)"
                                @click="selectField(field)"
                                @mouseenter="hoverFieldIndex = index"
                                @mouseleave="hoverFieldIndex = -1"
                            >
                                <div class="drag-handle" @click.stop>
                                    <el-icon><Rank /></el-icon>
                                </div>
                                <div class="field-content">
                                    <div class="field-form-item">
                                        <label class="field-form-label">{{ field.columnComment || '未命名' }}：</label>
                                        <div class="field-form-component">
                                            <!-- 文本输入 -->
                                            <el-input v-if="['input'].includes(field.componentType)" disabled placeholder="文本输入" />
                                            <el-input v-else-if="field.componentType === 'textarea'" disabled type="textarea" :rows="2" placeholder="多行文本" />
                                            <el-input-number v-else-if="field.componentType === 'input-number'" :model-value="0" disabled />
                                            <el-select v-else-if="field.componentType === 'select'" disabled placeholder="请选择" style="width:100%" />
                                            <el-radio-group v-else-if="field.componentType === 'radio'" disabled>
                                                <el-radio value="1">选项</el-radio>
                                            </el-radio-group>
                                            <el-checkbox v-else-if="field.componentType === 'checkbox'" disabled>选项</el-checkbox>
                                            <el-switch v-else-if="field.componentType === 'switch'" disabled />
                                            <el-date-picker v-else-if="field.componentType === 'date-picker'" disabled placeholder="选择日期" style="width:100%" />
                                            <el-time-picker v-else-if="field.componentType === 'time-picker'" disabled placeholder="选择时间" style="width:100%" />
                                            <el-time-select v-else-if="field.componentType === 'time-select'" disabled placeholder="选择时间" style="width:100%" />
                                            <el-cascader v-else-if="field.componentType === 'cascader'" disabled :options="[]" placeholder="请选择" style="width:100%" />
                                            <el-tree-select v-else-if="field.componentType === 'tree-select'" disabled :data="[]" placeholder="请选择" style="width:100%" />
                                            <el-slider v-else-if="field.componentType === 'slider'" :model-value="0" disabled style="width:80%" />
                                            <el-rate v-else-if="field.componentType === 'rate'" :model-value="0" disabled />
                                            <el-color-picker v-else-if="field.componentType === 'color-picker'" disabled />
                                            <el-input v-else-if="field.componentType === 'city-select'" disabled placeholder="选择城市" />
                                            <el-input v-else-if="field.componentType === 'map'" disabled placeholder="地图选择" />
                                            <el-button v-else-if="['upload', 'image-upload', 'audio', 'video'].includes(field.componentType)" disabled size="small">
                                                <el-icon><Upload /></el-icon>{{ { 'image-upload': '图片上传', 'audio': '音频', 'video': '视频' }[field.componentType] || '文件上传' }}
                                            </el-button>
                                            <el-transfer v-else-if="field.componentType === 'transfer'" disabled :data="[]" :model-value="[]" />
                                            <el-checkbox-group v-else-if="field.componentType === 'checkbox-group'" disabled>
                                                <el-checkbox value="1">选项</el-checkbox>
                                            </el-checkbox-group>
                                            <el-input v-else-if="field.componentType === 'phone'" disabled placeholder="手机号码" />
                                            <el-input v-else-if="field.componentType === 'editor'" disabled type="textarea" :rows="2" placeholder="富文本编辑器" />
                                            <el-input v-else-if="['input-relate', 'relate-dept', 'relate-user'].includes(field.componentType)" disabled placeholder="选择关联">
                                                <template #append>
                                                    <el-button disabled size="small">选择</el-button>
                                                </template>
                                            </el-input>
                                            <div v-else-if="field.componentType === REMARK_COMPONENT" class="remark-preview" style="border-left: 3px solid #409eff; padding: 6px 0 6px 10px;">
                                              <p style="margin: 0; color: #606266; font-size: 13px;">说明字段</p>
                                            </div>
                                            <el-input v-else disabled placeholder="组件预览" />
                                        </div>
                                    </div>
                                </div>
                                <div class="field-hover-actions" v-show="hoverFieldIndex === index">
                                    <el-button size="small" icon="CopyDocument" link @click.stop="copyField(index)" />
                                    <el-button size="small" type="danger" icon="Delete" link @click.stop="removeField(index)" />
                                </div>
                            </div>
                        </el-col>
                    </el-row>
                </div>
            </div>

            <!-- 右侧：字段属性/模块信息 -->
            <div class="right-panel">
                <el-tabs v-model="activeTab" class="right-tabs">
                    <el-tab-pane label="字段属性" name="field">
                        <div v-if="activeField" ref="fieldDetailRef" class="field-detail">
                            <el-form :model="activeField" label-width="90px" size="small">
                              <el-form-item label="字段名称" required>
                                <el-input v-model="activeField.columnComment" @input="handleCommentInput(activeField, $event)" @change="markChanged(activeField)" />
                              </el-form-item>
                                <el-form-item label="物理名称" required>
                                    <el-input v-model="activeField.columnName" :disabled="!!activeField.id" placeholder="只允许小写字母开头，含小写字母/数字/下划线" @change="markChanged(activeField)" />
                                </el-form-item>
                                <el-form-item label="数据类型">
                                    <el-input v-model="activeField.columnType" :disabled="true" />
                                </el-form-item>
                                <el-form-item label="控件类型">
                                    <el-select v-model="activeField.componentType" style="width:100%" @change="handleComponentTypeChange(activeField)">
                                        <el-option
                                            v-for="dict in lc_component_to_mysql_type"
                                            :key="dict.value"
                                            :label="dict.remark"
                                            :value="dict.label"
                                        />
                                    </el-select>
                                </el-form-item>
                                <el-form-item label="显示排序">
                                    <el-input-number v-model="activeField.sortOrder" :min="0" style="width:100%" @change="markChanged(activeField)" />
                                </el-form-item>
                                <el-form-item label="列宽">
                                    <el-select v-model="activeField.span" style="width:100%" @change="markChanged(activeField)">
                                        <el-option
                                            v-for="n in 24"
                                            :key="n"
                                            :label="n + '/24'"
                                            :value="n"
                                        />
                                    </el-select>
                                </el-form-item>
                                <el-divider content-position="left">字段提示</el-divider>
                                <el-form-item label="简短提示">
                                    <el-input v-model="activeField.shortHint" placeholder="显示在输入区右侧，如：（万元）" @change="markChanged(activeField)" />
                                </el-form-item>
                                <el-form-item label="提示说明">
                                    <el-input type="textarea" :rows="2" v-model="activeField.tipText" placeholder="添加/修改页校验不通过时弹出；字段下方单行显示，悬停看完整" @change="markChanged(activeField)" />
                                </el-form-item>
                                <el-form-item label="备注说明">
                                    <el-input type="textarea" :rows="2" v-model="activeField.remarkText" placeholder="仅作字段备注，不在页面展示" @change="markChanged(activeField)" />
                                </el-form-item>
                                <el-divider content-position="left" v-if="AUTO_WRITE_COMPONENTS.includes(activeField.componentType)">自动编写</el-divider>
                                <template v-if="AUTO_WRITE_COMPONENTS.includes(activeField.componentType)">
                                    <el-form-item label="启用自动编写">
                                        <el-switch v-model="activeField.autoWrite" :active-value="1" :inactive-value="0" @change="markChanged(activeField)" />
                                        <span class="auto-write-tip">启用后修改页该字段将显示「自动编写」按钮</span>
                                    </el-form-item>
                                    <el-form-item label="提示词模板" v-if="activeField.autoWrite === 1">
                                        <el-button type="primary" plain icon="MagicStick" @click="handleOpenPromptDialog(activeField)">一键生成提示词模板</el-button>
                                        <div class="auto-write-status" :class="{ 'is-warning': !activeField.autoWritePromptId }">
                                            <template v-if="activeField.autoWritePromptId">已关联提示词（ID：{{ activeField.autoWritePromptId }}），点击按钮可重新生成或修改</template>
                                            <template v-else>尚未生成提示词模板，请点击左侧按钮一键生成</template>
                                        </div>
                                    </el-form-item>
                                </template>
                                <el-divider content-position="left">页面显示</el-divider>
                                <template v-if="activeField.componentType !== REMARK_COMPONENT">
                                  <el-form-item label="必填">
                                      <el-switch v-model="activeField.isRequired" :active-value="1" :inactive-value="0" @change="markChanged(activeField)" />
                                  </el-form-item>
                                  <el-form-item label="查询">
                                      <el-switch v-model="activeField.isQuery" :active-value="1" :inactive-value="0" @change="markChanged(activeField)" />
                                  </el-form-item>
                                  <el-form-item label="列表">
                                      <el-switch v-model="activeField.isList" :active-value="1" :inactive-value="0" @change="markChanged(activeField)" />
                                  </el-form-item>
                                  <el-form-item label="添加">
                                      <el-switch v-model="activeField.isInsert" :active-value="1" :inactive-value="0" @change="markChanged(activeField)" />
                                  </el-form-item>
                                  <el-form-item label="编辑">
                                      <el-switch v-model="activeField.isEdit" :active-value="1" :inactive-value="0" @change="markChanged(activeField)" />
                                  </el-form-item>
                                  <el-form-item label="详情">
                                      <el-switch v-model="activeField.isDetail" :active-value="1" :inactive-value="0" @change="markChanged(activeField)" />
                                  </el-form-item>
                                  <el-divider content-position="left">导入导出</el-divider>
                                  <el-form-item label="导出">
                                      <el-switch v-model="activeField.isExport" :active-value="1" :inactive-value="0" @change="markChanged(activeField)" />
                                  </el-form-item>
                                  <el-form-item label="导入">
                                      <el-switch v-model="activeField.isImport" :active-value="1" :inactive-value="0" @change="markChanged(activeField)" />
                                  </el-form-item>
                                </template>
                                <template v-else>
                                  <div style="padding: 8px 0; color: #909399; font-size: 12px; line-height: 1.6;">
                                    <el-icon><InfoFilled /></el-icon>
                                    <span style="margin-left: 4px;">说明字段为只读展示型，不参与列表显示、查询、导入导出等操作</span>
                                  </div>
                                </template>
                                <el-divider content-position="left">校验规则</el-divider>
                                <template v-if="activeField.componentType !== REMARK_COMPONENT">
                                  <el-form-item label="是否唯一">
                                      <el-radio-group v-model="activeField.isUnique" @change="markChanged(activeField)">
                                          <el-radio :label="1">是</el-radio>
                                          <el-radio :label="0">否</el-radio>
                                      </el-radio-group>
                                  </el-form-item>
                                  <el-form-item label="日期格式" v-if="DATE_COMPONENTS.includes(activeField.componentType)">
                                      <el-input v-model="activeField.dateFormat" placeholder="YYYY-MM-DD" @change="markChanged(activeField)" />
                                  </el-form-item>
                                  <el-form-item label="数值范围" v-if="NUMBER_COMPONENTS.includes(activeField.componentType)">
                                      <el-row :gutter="8">
                                          <el-col :span="11">
                                              <el-input-number v-model="activeField.minimum" :min="0" placeholder="最小值" style="width:100%" @change="markChanged(activeField)" />
                                          </el-col>
                                          <el-col :span="2" style="text-align:center;line-height:32px;">~</el-col>
                                          <el-col :span="11">
                                              <el-input-number v-model="activeField.maximum" :min="0" placeholder="最大值" style="width:100%" @change="markChanged(activeField)" />
                                          </el-col>
                                      </el-row>
                                  </el-form-item>
                                  <el-form-item label="字符长度" v-if="TEXT_COMPONENTS.includes(activeField.componentType)">
                                      <el-row :gutter="8">
                                          <el-col :span="11">
                                              <el-input-number v-model="activeField.minLength" :min="0" placeholder="最小长度" style="width:100%" @change="markChanged(activeField)" />
                                          </el-col>
                                          <el-col :span="2" style="text-align:center;line-height:32px;">~</el-col>
                                          <el-col :span="11">
                                              <el-input-number v-model="activeField.maxLength" :min="0" placeholder="最大长度" style="width:100%" @change="markChanged(activeField)" />
                                          </el-col>
                                      </el-row>
                                  </el-form-item>
                                  <el-form-item label="正则验证" v-if="TEXT_COMPONENTS.includes(activeField.componentType)">
                                      <el-input v-model="activeField.matchRegExp" placeholder="请输入正则表达式" @change="markChanged(activeField)" />
                                  </el-form-item>
                                </template>
                                <template v-else>
                                  <div style="padding: 8px 0; color: #909399; font-size: 12px; line-height: 1.6;">
                                    <el-icon><InfoFilled /></el-icon>
                                    <span style="margin-left: 4px;">说明字段不支持校验规则配置</span>
                                  </div>
                                </template>
                                <el-form-item label="关联模型" v-if="activeField.componentType === 'input-relate'">
                                    <el-input v-model="activeField.relate" placeholder="选择关联表" readonly>
                                        <template #append>
                                            <el-button icon="Search" @click="handleSelectRelateTable" />
                                        </template>
                                    </el-input>
                                </el-form-item>
                                <el-form-item label="选择类别" v-if="activeField.componentType === 'input-relate'">
                                    <el-select v-model="activeField.relateType" style="width:100%" @change="markChanged(activeField)">
                                        <el-option label="选择他表数据" value="select" />
                                        <el-option label="部分填写" value="part_fill" />
                                        <el-option label="添加他表数据" value="insert" />
                                        <el-option label="多模块选择" value="multi_module" />
                                        <el-option label="快速添加" value="quick_add" />
                                    </el-select>
                                </el-form-item>
                                <el-form-item label="数量限制" v-if="['input-relate', 'upload', 'image-upload'].includes(activeField.componentType)">
                                    <el-input-number v-model="activeField.selectLimit" :min="1" style="width:100%" @change="markChanged(activeField)" />
                                </el-form-item>
                                <el-divider content-position="left" v-if="activeField.componentType === 'map'">地图配置</el-divider>
                                <el-form-item label="地图模式" v-if="activeField.componentType === 'map'">
                                    <el-radio-group
                                        :model-value="activeField.options === 'path' ? 'path' : 'picker'"
                                        @change="(v) => { activeField.options = v; if (v === 'path') { activeField.columnType = 'TEXT'; } else { activeField.columnType = 'VARCHAR(255)'; } markChanged(activeField); }">
                                        <el-radio-button value="picker">地点选点</el-radio-button>
                                        <el-radio-button value="path">路线规划</el-radio-button>
                                    </el-radio-group>
                                </el-form-item>
                                <el-divider content-position="left" v-if="FILE_UPLOAD_COMPONENTS.includes(activeField.componentType)">上传配置</el-divider>
                                <template v-if="FILE_UPLOAD_COMPONENTS.includes(activeField.componentType)">
                                    <el-form-item label="文件大小">
                                        <el-radio-group
                                            :model-value="(!activeField.fileSize || activeField.fileSize === 0) ? 'nolimit' : 'limit'"
                                            @change="(v) => { if (v === 'nolimit') { activeField.fileSize = 0; } else { activeField.fileSize = activeField.fileSize || 5; } markChanged(activeField); }">
                                            <el-radio-button value="nolimit">不限制</el-radio-button>
                                            <el-radio-button value="limit">限制</el-radio-button>
                                        </el-radio-group>
                                        <el-input-number v-if="activeField.fileSize != null && activeField.fileSize > 0"
                                            v-model="activeField.fileSize" :min="1" :step="10" :controls="false" style="width:110px;margin-left:8px;" />
                                        <span v-if="activeField.fileSize != null && activeField.fileSize > 0" style="margin-left:4px;color:#909399;">MB</span>
                                    </el-form-item>
                                    <el-form-item label="合计大小">
                                        <el-radio-group
                                            :model-value="(!activeField.fileTotalSize || activeField.fileTotalSize === 0) ? 'nolimit' : 'limit'"
                                            @change="(v) => { if (v === 'nolimit') { activeField.fileTotalSize = 0; } else { activeField.fileTotalSize = activeField.fileTotalSize || 20; } markChanged(activeField); }">
                                            <el-radio-button value="nolimit">不限制</el-radio-button>
                                            <el-radio-button value="limit">限制</el-radio-button>
                                        </el-radio-group>
                                        <el-input-number v-if="activeField.fileTotalSize != null && activeField.fileTotalSize > 0"
                                            v-model="activeField.fileTotalSize" :min="1" :step="10" :controls="false" style="width:110px;margin-left:8px;" />
                                        <span v-if="activeField.fileTotalSize != null && activeField.fileTotalSize > 0" style="margin-left:4px;color:#909399;">MB（所有文件合计）</span>
                                    </el-form-item>
                                    <el-form-item label="文件格式">
                                        <el-radio-group
                                            :model-value="(!activeField.fileType) ? 'nolimit' : 'limit'"
                                            @change="(v) => { if (v === 'nolimit') { activeField.fileType = ''; } else { activeField.fileType = activeField.fileType || 'doc,docx,pdf'; } markChanged(activeField); }">
                                            <el-radio-button value="nolimit">不限制</el-radio-button>
                                            <el-radio-button value="limit">限制</el-radio-button>
                                        </el-radio-group>
                                        <el-input v-if="activeField.fileType"
                                            v-model="activeField.fileType" placeholder="逗号分隔，如：jpg,png,pdf" style="width:200px;margin-left:8px;" @change="markChanged(activeField)" />
                                    </el-form-item>
                                </template>
                                <el-divider content-position="left" v-if="REMOTE_DATA_COMPONENTS.includes(activeField.componentType)">数据源配置</el-divider>
                                <el-form-item label="数据源类型" v-if="REMOTE_DATA_COMPONENTS.includes(activeField.componentType)">
                                    <el-radio-group
                                        :model-value="resolveOptionType(activeField)"
                                        @change="(v) => handleOptionSourceChange(activeField, v)"
                                    >
                                        <el-radio value="text">文本选项</el-radio>
                                        <el-radio value="remote">远程分类树</el-radio>
                                    </el-radio-group>
                                </el-form-item>
                                <el-form-item label="选项内容" v-if="REMOTE_DATA_COMPONENTS.includes(activeField.componentType) && resolveOptionType(activeField) === 'text'">
                                    <el-input
                                        type="textarea"
                                        :rows="3"
                                        v-model="activeField.options"
                                        placeholder="格式：值:标签,值:标签 或 选项1,选项2；也可填 JSON 数组"
                                        @change="markChanged(activeField)"
                                    />
                                </el-form-item>
                                <el-form-item label="分类配置" v-if="REMOTE_DATA_COMPONENTS.includes(activeField.componentType) && resolveOptionType(activeField) === 'remote'">
                                    <el-button type="primary" link icon="Setting" @click="handleEditCategory(activeField)">配置节点</el-button>
                                </el-form-item>
                                <el-form-item label="左树显示" v-if="TREE_DISPLAY_COMPONENTS.includes(activeField.componentType)">
                                    <el-switch v-model="activeField.isTree" :active-value="1" :inactive-value="0" @change="handleIsTreeChange(activeField)" />
                                    <span style="margin-left:8px;font-size:12px;color:#909399;">开启后将在列表页左侧显示树形分类</span>
                                </el-form-item>
                                <el-divider content-position="left">选项卡配置</el-divider>
                                <el-form-item label="选项卡显示">
                                    <el-switch v-model="activeField.tabDisplay" active-value="1" inactive-value="0" @change="markChanged(activeField)" />
                                    <span style="margin-left:8px;font-size:12px;color:#909399;">启用后该字段将作为独立选项卡展示，选项卡名称为字段名称</span>
                                </el-form-item>
                            </el-form>
                        </div>
                        <div v-else class="empty-detail">
                            <el-icon class="empty-icon"><Info /></el-icon>
                            <p>点击中间字段查看属性</p>
                        </div>
                    </el-tab-pane>
                    <el-tab-pane label="模块信息" name="module">
                        <div class="module-detail" v-loading="categoryTreeLoading">
                            <el-form ref="moduleFormRef" :model="moduleForm" :rules="moduleRules" label-width="100px" size="small">
                                <el-form-item label="归属分类" prop="categoryId">
                                    <el-tree-select v-model="moduleForm.categoryId" :data="categoryOptions"
                                        :props="{ value: 'id', children: 'children' }" value-key="id"
                                        placeholder="选择所属分类" check-strictly />
                                </el-form-item>
                                <el-form-item label="业务模块" prop="moduleName">
                                    <el-input v-model="moduleForm.moduleName" placeholder="请输入业务模块名(如system)"
                                        @input="handleModuleFormNameInput" />
                                </el-form-item>
                                <el-form-item label="物理名称" prop="tableName">
                                    <el-input v-model="moduleForm.tableName" placeholder="请输入表名称(模块名拼音前缀)"
                                        :disabled="moduleForm.id != null" />
                                </el-form-item>
                                <el-form-item label="描述备注" prop="tableComment">
                                    <el-input v-model="moduleForm.tableComment" type="textarea" placeholder="请输入描述内容" />
                                </el-form-item>
                                <el-form-item label="启用工作流" prop="isWorkflowEnabled">
                                    <el-switch v-model="moduleForm.isWorkflowEnabled" active-value="1" inactive-value="0" @change="handleModuleFormWorkflowChange" />
                                </el-form-item>
                                <el-form-item label="关联流程" prop="flowCode" v-if="moduleForm.isWorkflowEnabled === '1'">
                                    <el-input v-model="moduleForm.flowCode" placeholder="请选择流程编码" readonly>
                                        <template #append>
                                            <el-button icon="Search" @click="handleSelectModuleFlow" />
                                        </template>
                                    </el-input>
                                </el-form-item>
                                <el-form-item label="选项卡位置" prop="tabPosition">
                                    <el-select v-model="moduleForm.tabPosition" style="width:100%">
                                        <el-option label="上方" value="top" />
                                        <el-option label="右侧" value="right" />
                                        <el-option label="下方" value="bottom" />
                                        <el-option label="左侧" value="left" />
                                    </el-select>
                                </el-form-item>
                                <el-form-item label="列表展示形式" prop="listDisplayType">
                                    <el-select v-model="moduleForm.listDisplayType" style="width:100%" :disabled="!canConfigListDisplay">
                                        <el-option label="常规" value="table" />
                                        <el-option label="时间轴" value="timeline" />
                                        <el-option label="日历" value="calendar" />
                                        <el-option label="甘特图" value="gantt" />
                                        <el-option label="画廊" value="gallery" />
                                        <el-option label="图文" value="image-text" />
                                        <el-option label="题文" value="text-only" />
<!--                                        <el-option label="树" value="tree" />-->
                                        <el-option label="卡片" value="card" />
                                        <el-option label="折叠面板" value="collapse" />
                                    </el-select>
                                    <div v-if="!canConfigListDisplay" style="margin-top:4px;font-size:12px;color:#909399;">
                                        请先保存模块后再配置列表展示形式
                                    </div>
                                </el-form-item>
                                <el-form-item label="时间字段" prop="displayTimeField"
                                    v-if="canConfigListDisplay && TIME_DISPLAY_TYPES.includes(moduleForm.listDisplayType)">
                                    <el-select v-model="moduleForm.displayTimeField" style="width:100%" clearable
                                        placeholder="请选择对应时间字段" no-data-text="当前模块暂无日期选择字段"
                                        @change="handleTimeFieldChange">
                                        <el-option v-for="field in timeFieldOptions" :key="field.columnName"
                                            :label="field.columnComment" :value="field.columnName" />
                                    </el-select>
                                </el-form-item>
                                <el-form-item label="结束时间字段" prop="displayEndTimeField"
                                    v-if="canConfigListDisplay && END_TIME_DISPLAY_TYPES.includes(moduleForm.listDisplayType)">
                                    <el-select v-model="moduleForm.displayEndTimeField" style="width:100%" clearable
                                        placeholder="可选，配置后按时间段展示" no-data-text="当前模块暂无日期选择字段">
                                        <el-option v-for="field in endTimeFieldOptions" :key="field.columnName"
                                            :label="field.columnComment" :value="field.columnName" />
                                    </el-select>
                                    <div style="margin-top:4px;font-size:12px;color:#909399;">
                                        配置后日历/甘特图按「开始~结束」时间段展示，不配置则为单日展示
                                    </div>
                                </el-form-item>
                                <el-form-item :label="allowVideoField ? '图片/视频字段' : '图片字段'" prop="displayImageField"
                                    v-if="canConfigListDisplay && IMAGE_DISPLAY_TYPES.includes(moduleForm.listDisplayType)">
                                    <el-select v-model="moduleForm.displayImageField" style="width:100%" clearable
                                        :placeholder="allowVideoField ? '请选择对应图片或视频字段' : '请选择对应图片字段'"
                                        :no-data-text="allowVideoField ? '当前模块暂无图片/视频字段' : '当前模块暂无图片上传字段'">
                                        <el-option v-for="field in imageFieldOptions" :key="field.columnName"
                                            :label="field.columnComment" :value="field.columnName" />
                                    </el-select>
                                </el-form-item>
                                <el-form-item label="手机版内容页" prop="mobileFormStyle">
                                    <el-select v-model="moduleForm.mobileFormStyle" style="width:100%">
                                        <el-option label="一行一字段且标题带背景" value="single-bg" />
                                        <el-option label="两行一字段且标题带背景" value="double-bg" />
                                        <el-option label="一行一字段且标题无背景" value="single-plain" />
                                        <el-option label="两行一字段且标题无背景" value="double-plain" />
                                    </el-select>
                                    <div style="margin-top:4px;font-size:12px;color:#909399;">
                                        控制手机端内容页（新增/修改/详情）字段标签的布局与样式
                                    </div>
                                </el-form-item>
                            </el-form>
                            <div class="module-form-footer">
                                <el-button type="primary" size="small" @click="submitModuleForm" :loading="moduleSubmitting">保存模块信息</el-button>
                            </div>
                        </div>
                    </el-tab-pane>
                </el-tabs>
            </div>
        </div>
    </div>

    <!-- 关联表选择对话框 -->
    <el-dialog title="选择关联模型" v-model="tableSelectOpen" width="900px" append-to-body>
        <el-form :inline="true" :model="tableSelectQuery" class="table-select-query" @submit.prevent>
            <el-form-item label="模块名称">
                <el-input v-model="tableSelectQuery.moduleName" placeholder="请输入模块名称" clearable @keyup.enter="handleTableSelectQuery" />
            </el-form-item>
            <el-form-item label="物理名称">
                <el-input v-model="tableSelectQuery.tableName" placeholder="请输入物理名称" clearable @keyup.enter="handleTableSelectQuery" />
            </el-form-item>
            <el-form-item>
                <el-button type="primary" icon="Search" @click="handleTableSelectQuery">查询</el-button>
                <el-button icon="Refresh" @click="resetTableSelectQuery">重置</el-button>
            </el-form-item>
        </el-form>
        <el-table v-loading="tableSelectLoading" :data="tableSelectList" max-height="500">
            <el-table-column label="模块名称" align="center" prop="moduleName" />
            <el-table-column label="物理名称" align="center" prop="tableName" />
            <el-table-column label="操作" align="center">
                <template #default="scope">
                    <el-button link type="primary" icon="Check" @click="handleRelateTableSelected(scope.row)">选择</el-button>
                </template>
            </el-table-column>
        </el-table>
        <pagination v-show="tableSelectTotal > 0" :total="tableSelectTotal" v-model:page="tableSelectQuery.pageNum"
            v-model:limit="tableSelectQuery.pageSize" @pagination="loadTableSelectList" />
    </el-dialog>

    <!-- 流程选择对话框 -->
    <el-dialog title="选择流程" v-model="moduleFlowOpen" width="800px" append-to-body>
        <el-table v-loading="moduleFlowLoading" :data="moduleFlowList">
            <el-table-column label="流程编码" align="center" prop="flowCode" />
            <el-table-column label="流程名称" align="center" prop="flowName" />
            <el-table-column label="版本" align="center" prop="version" />
            <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
                <template #default="scope">
                    <el-button link type="primary" icon="Check" @click="handleModuleFlowSelected(scope.row)">选择</el-button>
                </template>
            </el-table-column>
        </el-table>
        <pagination v-show="moduleFlowTotal > 0" :total="moduleFlowTotal" v-model:page="moduleFlowQueryParams.pageNum"
            v-model:limit="moduleFlowQueryParams.pageSize" @pagination="getModuleFlowList" />
    </el-dialog>

    <!-- 一键生成提示词模板对话框 -->
    <PromptDialog v-model="promptDialogVisible" :field-comment="promptDialogData.fieldComment"
        :module-name="promptDialogData.moduleName" :mode="promptDialogData.mode"
        :sub-module-name="promptDialogData.subModuleName" :sub-columns="promptDialogData.subColumns"
        :prompt-id="promptDialogData.promptId" @success="handlePromptSaved" />
</template>

<script setup name="VisualColumn">
import { listModelColumn, listModelColumnWithParam, getModelTable, updateModelColumn, updateModelColumnSort, addModelColumn, batchSaveModelColumn, delModelColumn, listModelTable, updateModelTable } from "@/api/lowCode/model";
import PromptDialog from '@/components/AutoWrite/PromptDialog.vue';
import { getCurrentInstance, ref, onMounted, nextTick, watchEffect, computed, watch, reactive } from "vue";
import { ElMessage } from 'element-plus';
import { useRoute } from "vue-router";
import { getAppPath } from '@/utils/huidiandian';
import { List, Grid, Setting, Plus, Check, Rank, Edit, Ticket, Document, Timer, Select as SelectIcon, Upload, Link, Phone, Star, CopyDocument, Search, WarningFilled, InfoFilled } from '@element-plus/icons-vue';
import { useDict } from "@/utils/dict";
import { pinyin } from 'pinyin-pro';
import { listCategoryTree } from "@/api/system/categoryTree";
import { listDefinition } from "@/api/flow/definition";

const { proxy } = getCurrentInstance();
const route = useRoute();

const { lc_component_to_mysql_type } = useDict("lc_component_to_mysql_type");

// 组件类型常量
const DATE_COMPONENTS = ['date-picker', 'time-picker', 'time-select'];
const NUMBER_COMPONENTS = ['input-number', 'slider', 'rate'];
const TEXT_COMPONENTS = ['input', 'textarea'];

// 全宽组件：占据一整行（含关联型相关字段）
const FULL_ROW_COMPONENTS = ['textarea', 'upload', 'image-upload', 'audio', 'video', 'editor', 'code-editor', 'transfer', 'map', 'remark', 'input-relate', 'relate-dept', 'relate-user'];

// 说明字段类型
const REMARK_COMPONENT = 'remark';

// 支持自动编写配置的组件类型（富文本、相关字段）
const AUTO_WRITE_COMPONENTS = ['editor', 'input-relate'];

// 需要远程数据源配置的组件类型
const REMOTE_DATA_COMPONENTS = ["select", "cascader", "checkbox", "radio", "tree-select", "transfer", "checkbox-group"];

// 支持左树显示的组件类型
const TREE_DISPLAY_COMPONENTS = ["select", "radio", "cascader", "tree-select"];

// 上传型组件（支持文件大小/格式限制配置）
const FILE_UPLOAD_COMPONENTS = ['upload', 'image-upload', 'audio', 'video'];

// 列表页展示形式中需要选择时间字段的样式
const TIME_DISPLAY_TYPES = ['timeline', 'calendar', 'gantt'];

// 列表页展示形式中支持配置结束时间字段的样式（日历/甘特图按时间段展示）
const END_TIME_DISPLAY_TYPES = ['calendar', 'gantt'];

// 列表页展示形式中需要选择图片字段的样式（卡片/折叠面板需显式配置，未配置则不展示图片）
const IMAGE_DISPLAY_TYPES = ['gallery', 'image-text', 'card', 'collapse'];

// 支持选择视频字段的展示形式（画廊/图文仅支持图片字段）
const VIDEO_FIELD_MODES = ['card', 'collapse'];

/** 模块是否已保存（有ID才可配置展示形式） */
const canConfigListDisplay = computed(() => !!moduleForm.value.id);
/** 时间字段候选（已保存的日期选择类字段） */
const timeFieldOptions = computed(() => fields.value.filter(f => f.componentType === 'date-picker'));
/** 结束时间字段候选（排除已选的时间字段，避免同一字段既作开始又作结束） */
const endTimeFieldOptions = computed(() =>
    timeFieldOptions.value.filter(f => f.columnName !== moduleForm.value.displayTimeField)
);
/** 当前展示形式是否支持视频字段 */
const allowVideoField = computed(() => VIDEO_FIELD_MODES.includes(moduleForm.value.listDisplayType));
/** 图片字段候选（已保存的图片上传字段；卡片/折叠面板额外支持视频字段） */
const imageFieldOptions = computed(() => {
    const types = allowVideoField.value ? ['image-upload', 'video'] : ['image-upload'];
    return fields.value.filter(f => types.includes(f.componentType));
});

/** 根据组件类型获取默认列宽 */
function getDefaultSpan(componentType) {
    return FULL_ROW_COMPONENTS.includes(componentType) ? 24 : 12;
}

/** 获取组件类型的中文显示名 */
function getComponentRemark(componentType) {
    const dict = lc_component_to_mysql_type.value.find(d => d.label === componentType);
    return dict ? dict.remark : componentType;
}

/** 字段名称输入时自动生成物理名称（仅新增模式） */
function handleCommentInput(field, val) {
    if (field.id != null || !val) return;
    if (field.columnName && field._autoInitial !== field.columnName) return; // 用户已手动修改
    const initials = pinyin(val, { pattern: 'first', type: 'array' }).join('').toLowerCase();
    const safeInitials = initials.replace(/[^a-z0-9_]/g, '');
    field.columnName = safeInitials || '';
    field._autoInitial = safeInitials;
}

const modelTable = ref({});
const fields = ref([]);
const activeField = ref(null);
const deletedFieldIds = ref([]);
const fieldDetailRef = ref(null);
const dropZoneRef = ref(null);
const componentTypes = ref([]);
const draggingType = ref(null);
const draggingFieldIndex = ref(-1);
const dropTargetIndex = ref(-1);
const _tempIdCounter = ref(0);
const hoverFieldIndex = ref(-1);

// 选项卡状态
const activeTab = ref('field');

// 模块信息表单状态
const moduleForm = ref({
    id: undefined,
    categoryId: undefined,
    tableName: '',
    moduleName: '',
    tableComment: '',
    flowCode: undefined,
    isWorkflowEnabled: '0',
    tabPosition: 'top',
    listDisplayType: 'table',
    displayTimeField: '',
    displayEndTimeField: '',
    displayImageField: '',
    mobileFormStyle: 'single-plain'
});
const moduleFormRef = ref(null);
const moduleSubmitting = ref(false);
const categoryOptions = ref([]);
const categoryTreeLoading = ref(false);

// 模块表单校验规则
const moduleRules = {
    categoryId: [
        { required: true, message: "所属分类不能为空", trigger: "blur" }
    ],
    moduleName: [
        { required: true, message: "业务模块名不能为空", trigger: "blur" }
    ],
    tableName: [
        { required: true, message: "表名称不能为空", trigger: "blur" }
    ],
    tableComment: [
        { required: true, message: "表描述不能为空", trigger: "blur" }
    ]
};

// 流程选择对话框状态
const moduleFlowOpen = ref(false);
const moduleFlowLoading = ref(false);
const moduleFlowList = ref([]);
const moduleFlowTotal = ref(0);
const moduleFlowQueryParams = reactive({
    pageNum: 1,
    pageSize: 10,
    flowCode: undefined,
    flowName: undefined
});

/** 监听 modelTable 变化同步到 moduleForm */
watch(modelTable, (val) => {
    if (val && val.id) {
        moduleForm.value = {
            id: val.id,
            categoryId: val.categoryId,
            tableName: val.tableName || '',
            moduleName: val.moduleName || '',
            tableComment: val.tableComment || '',
            flowCode: val.flowCode,
            isWorkflowEnabled: val.isWorkflowEnabled || '0',
            tabPosition: val.tabPosition || 'top',
            listDisplayType: val.listDisplayType || 'table',
            displayTimeField: val.displayTimeField || '',
            displayEndTimeField: val.displayEndTimeField || '',
            displayImageField: val.displayImageField || '',
            mobileFormStyle: val.mobileFormStyle || 'single-plain'
        };
    }
}, { immediate: true, deep: true });

const tableIdParam = ref(route.params && route.params.id);

/** 组件类型图标映射 */
function getTypeIcon(type) {
    const iconMap = {
        'input': Edit,
        'textarea': Document,
        'input-number': Ticket,
        'select': SelectIcon,
        'radio': SelectIcon,
        'checkbox': SelectIcon,
        'date-picker': Timer,
        'time-picker': Timer,
        'time-select': Timer,
        'switch': Plus,
        'slider': Rank,
        'rate': Star,
        'upload': Upload,
        'image-upload': Upload,
        'audio': Upload,
        'video': Upload,
        'cascader': List,
        'tree-select': List,
        'input-relate': Link,
        'relate-dept': Link,
        'relate-user': Link,
        'transfer': List,
        'checkbox-group': SelectIcon,
        'color-picker': Edit,
        'city-select': Edit,
        'map': Edit,
        'phone': Phone,
        'editor': Document,
        'remark': InfoFilled,
    };
    return iconMap[type] || Edit;
}

/** 组件类型分类映射 */
const TYPE_CATEGORIES = [
    {
        name: '输入型组件',
        labels: ['input', 'textarea', 'input-number', 'date-picker', 'time-picker', 'time-select', 'switch', 'slider', 'rate', 'phone', 'editor']
    },
    {
        name: '选择型组件',
        labels: ['select', 'radio', 'checkbox', 'cascader', 'tree-select', 'transfer', 'checkbox-group', 'color-picker', 'city-select', 'map']
    },
    {
        name: '关联型组件',
        labels: ['input-relate', 'relate-dept', 'relate-user']
    },
    {
        name: '上传型组件',
        labels: ['upload', 'image-upload', 'audio', 'video']
    },
    {
        name: '说明型组件',
        labels: ['remark']
    }
];

/** 获取组件类型分类组 */
function groupComponentTypes(dict) {
    return TYPE_CATEGORIES.map(cat => ({
        name: cat.name,
        items: dict.filter(t => cat.labels.includes(t.label))
    })).filter(g => g.items.length > 0);
}

/** 组件类型总数 */
const totalTypeCount = computed(() => {
    return componentTypes.value.reduce((sum, g) => sum + g.items.length, 0);
});

/** 初始化组件类型列表 */
function initComponentTypes() {
    if (lc_component_to_mysql_type.value && lc_component_to_mysql_type.value.length > 0) {
        componentTypes.value = groupComponentTypes(lc_component_to_mysql_type.value);
    } else {
        // 字典加载完成前的默认数据
        const fallback = [
            { label: 'input', remark: '文本输入', value: 'varchar(255)' },
            { label: 'textarea', remark: '文本域', value: 'text' },
            { label: 'input-number', remark: '数值输入', value: 'int(11)' },
            { label: 'select', remark: '下拉选择', value: 'varchar(100)' },
            { label: 'radio', remark: '单选框', value: 'varchar(50)' },
            { label: 'checkbox', remark: '多选框', value: 'varchar(200)' },
            { label: 'date-picker', remark: '日期选择', value: 'datetime' },
            { label: 'switch', remark: '开关', value: 'char(1)' },
            { label: 'upload', remark: '文件上传', value: 'varchar(500)' },
            { label: 'image-upload', remark: '图片上传', value: 'varchar(500)' },
            { label: 'remark', remark: '说明字段', value: 'text' },
        ];
        componentTypes.value = groupComponentTypes(fallback);
    }
}

/** 监听字典加载 */
watchEffect(() => {
    if (lc_component_to_mysql_type.value && lc_component_to_mysql_type.value.length > 0) {
        initComponentTypes();
    }
});

function getList() {
    const params = {
        page: 1,
        size: 200,
        tableId: tableIdParam.value,
        columnCategory: 'business'
    };
    listModelColumn(params).then(response => {
        const records = response.data.records || [];
        fields.value = records.filter(item => item.columnCategory === 'business').map(item => ({
            ...item,
            span: item.span != null ? item.span : getDefaultSpan(item.componentType),
            isTree: item.isTree != null ? item.isTree : 0,
            isQuery: item.isQuery != null ? item.isQuery : 0,
            isRequired: item.isRequired != null ? item.isRequired : 0,
            isList: item.isList != null ? item.isList : 0,
            isInsert: item.isInsert != null ? item.isInsert : 0,
            isEdit: item.isEdit != null ? item.isEdit : 0,
            isDetail: item.isDetail != null ? item.isDetail : 0,
            isExport: item.isExport != null ? item.isExport : 0,
            isImport: item.isImport != null ? item.isImport : 0,
            tabDisplay: item.tabDisplay != null ? String(item.tabDisplay) : '0',
            autoWrite: Number(item.autoWrite) === 1 ? 1 : 0,
            _isChanged: false
        }));
        fields.value.sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0));
        // 默认选中第一个字段
        if (fields.value.length > 0) {
            if (!activeField.value || !fields.value.find(f => fieldEquals(f, activeField.value))) {
                selectField(fields.value[0]);
            }
        } else {
            activeField.value = null;
        }
    });
}

/** 创建空字段模板 */
function createEmptyField(typeLabel) {
    const dict = lc_component_to_mysql_type.value.find(d => d.label === typeLabel);
    const isOptionComponent = REMOTE_DATA_COMPONENTS.includes(typeLabel);
    _tempIdCounter.value++;
    return {
        _tempId: 'new_' + _tempIdCounter.value,
        id: undefined,
        tableId: tableIdParam.value,
        columnName: '',
        columnComment: '',
        columnType: isOptionComponent ? 'VARCHAR(255)' : (dict ? dict.value : 'varchar(255)'),
        componentType: typeLabel || 'input',
        span: getDefaultSpan(typeLabel),
        columnCategory: 'business',
        sortOrder: fields.value.length + 1,
        isRequired: 0,
        isQuery: typeLabel === REMARK_COMPONENT ? 0 : 0,
        isList: typeLabel === REMARK_COMPONENT ? 0 : 1,
        isInsert: typeLabel === REMARK_COMPONENT ? 0 : 1,
        isEdit: typeLabel === REMARK_COMPONENT ? 0 : 1,
        isDetail: typeLabel === REMARK_COMPONENT ? 0 : 1,
        isExport: typeLabel === REMARK_COMPONENT ? 0 : 1,
        isImport: typeLabel === REMARK_COMPONENT ? 0 : 1,
        isUnique: 0,
        selectLimit: 1,
        fileSize: 0,
        fileType: '',
        fileTotalSize: 0,
        relate: undefined,
        relateType: undefined,
        minimum: undefined,
        maximum: undefined,
        minLength: undefined,
        maxLength: undefined,
        matchRegExp: undefined,
        dateFormat: '',
        isTree: 0,
        tabDisplay: '0',
        optionType: isOptionComponent ? 'text' : undefined,
        options: isOptionComponent ? '' : undefined,
        shortHint: undefined,
        tipText: undefined,
        remarkText: undefined,
        autoWrite: 0,
        autoWritePromptId: undefined,
        _isChanged: true
    };
}

/** 安全的字段对象对比：避免 undefined === undefined 导致全部高亮 */
function fieldEquals(a, b) {
    if (!a || !b) return false;
    if (a.id != null && b.id != null) return a.id === b.id;
    if (a._tempId != null && b._tempId != null) return a._tempId === b._tempId;
    return a === b;
}

// === 拖拽处理 ===

/** 左侧类型拖拽开始 */
function handleTypeDragStart(event, type) {
    draggingType.value = type;
    event.dataTransfer.effectAllowed = 'copy';
    event.dataTransfer.setData('text/plain', type.label);
}

function handleDragEnd() {
    draggingType.value = null;
    draggingFieldIndex.value = -1;
    dropTargetIndex.value = -1;
}

/** 父容器统一处理 dragover：计算插入位置 */
function handleDragOver(event) {
    const dropZone = event.currentTarget;
    const rect = dropZone.getBoundingClientRect();
    const y = event.clientY - rect.top;

    // 根据鼠标 Y 坐标计算插入位置
    const children = dropZone.querySelectorAll('.field-card');
    let targetIdx = children.length;
    children.forEach((child, idx) => {
        const childRect = child.getBoundingClientRect();
        const childMid = childRect.top - rect.top + childRect.height / 2;
        if (y < childMid && targetIdx > idx) {
            targetIdx = idx;
        }
    });
    dropTargetIndex.value = targetIdx;
    event.dataTransfer.dropEffect = draggingType.value ? 'copy' : 'move';
}

/** 父容器统一处理 drop */
function handleDrop(event) {
    if (draggingType.value) {
        // 从左侧调色板拖拽 - 在目标位置新建字段
        const targetIdx = dropTargetIndex.value >= 0 ? dropTargetIndex.value : fields.value.length;
        const newField = createEmptyField(draggingType.value.label);
        fields.value.splice(targetIdx, 0, newField);
        // 更新后续字段排序
        fields.value.forEach((f, idx) => {
            f.sortOrder = idx + 1;
        });
        draggingType.value = null;
        dropTargetIndex.value = -1;
        selectField(newField);
        proxy.$modal.msgSuccess('已添加新字段：' + newField.columnComment);
    } else if (draggingFieldIndex.value >= 0) {
        // 中间字段排序拖拽
        let targetIdx = dropTargetIndex.value;
        if (targetIdx < 0) targetIdx = fields.value.length;

        // 从原位置移除
        const item = fields.value.splice(draggingFieldIndex.value, 1)[0];
        // 调整目标索引（移除源后位置偏移）
        const adjustedTarget = draggingFieldIndex.value < targetIdx ? targetIdx - 1 : targetIdx;
        fields.value.splice(adjustedTarget, 0, item);

        // 更新排序
        fields.value.forEach((f, idx) => {
            if (f.sortOrder !== idx + 1) {
                f.sortOrder = idx + 1;
                f._isChanged = true;
            }
        });
        draggingFieldIndex.value = -1;
        dropTargetIndex.value = -1;
    }
}

/** 中间字段拖拽开始 */
function handleFieldDragStart(event, index) {
    draggingFieldIndex.value = index;
    event.dataTransfer.effectAllowed = 'move';
}

// === 字段操作 ===

/** 点击选中字段，右侧显示详情 */
function selectField(field) {
    activeField.value = field;
    nextTick(() => {
        if (fieldDetailRef.value) {
            fieldDetailRef.value.scrollTop = 0;
        }
    });
}

/** 滚动到指定字段卡片 */
function scrollToField(field) {
    nextTick(() => {
        const card = dropZoneRef.value?.querySelector('.field-card.is-active');
        if (card) {
            card.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
        }
    });
}

/** 标记字段已修改 */
function markChanged(field) {
    field._isChanged = true;
}

/** 控件类型变更联动SQL类型 */
function handleComponentTypeChange(field) {
    const dict = lc_component_to_mysql_type.value.find(item => item.label === field.componentType);
    if (dict) {
        field.columnType = dict.value;
    }
    if (REMOTE_DATA_COMPONENTS.includes(field.componentType)) {
        if (!field.optionType) {
            field.optionType = 'text';
            if (field.options == null) {
                field.options = '';
            }
        }
        if (field.optionType === 'text') {
            field.columnType = 'VARCHAR(255)';
        }
    } else {
        field.optionType = undefined;
    }
    // 切换到上传型组件时补齐上传配置，保证发布注入按「已配置」处理
    if (FILE_UPLOAD_COMPONENTS.includes(field.componentType)) {
        if (field.fileSize == null) field.fileSize = 0;
        if (field.fileType == null) field.fileType = '';
        if (field.fileTotalSize == null) field.fileTotalSize = 0;
    }
    field._isChanged = true;
}

/** 复制字段 */
function copyField(index) {
    const field = fields.value[index];
    const newField = {
        ...createEmptyField(field.componentType),
        columnComment: field.columnComment + '(副本)',
        columnName: field.columnName ? field.columnName + '_copy' : '',
        span: field.span,
        sortOrder: fields.value.length + 1
    };
    fields.value.splice(index + 1, 0, newField);
    fields.value.forEach((f, idx) => {
        f.sortOrder = idx + 1;
    });
}

/** 移除字段 */
function removeField(index) {
    const field = fields.value[index];
    proxy.$modal.confirm('确认移除字段"' + (field.columnComment || field.columnName || '未命名') + '"？').then(() => {
        // 如果该字段已有数据库 ID，记录待删除
        if (field.id) {
            deletedFieldIds.value.push(field.id);
        }
        fields.value.splice(index, 1);
        fields.value.forEach((f, idx) => {
            if (f.sortOrder !== idx + 1) {
                f.sortOrder = idx + 1;
                f._isChanged = true;
            }
        });
        if (activeField.value && (activeField.value.id === field.id || activeField.value._tempId === field._tempId)) {
            activeField.value = fields.value.length > 0 ? fields.value[Math.min(index, fields.value.length - 1)] : null;
        }
    }).catch(() => {});
}

/** 批量保存 */
function handleSaveAll() {
    const changedFields = fields.value.filter(f => f._isChanged);
    const hasDeleted = deletedFieldIds.value.length > 0;

    if (changedFields.length === 0 && !hasDeleted) {
        ElMessage.info('没有需要保存的更改');
        return;
    }

    if (changedFields.length > 0) {
        // 校验新建字段必须有名称
        const unnamedField = changedFields.find(f => !f.id && !f.columnName);
        if (unnamedField) {
            proxy.$modal.msgError('新建字段必须填写物理名称');
            return;
        }
        const invalidNameField = changedFields.find(f => f.columnName && !/^[a-z][a-z0-9_]{0,63}$/.test(f.columnName));
        if (invalidNameField) {
            proxy.$modal.msgError('物理名称必须以小写字母开头，且仅包含字母、数字、下划线，不超过64个字符');
            return;
        }
        // 启用自动编写但未生成提示词模板时阻止保存，避免生成页按钮点击后无可用提示词
        const missingPromptField = changedFields.find(f => AUTO_WRITE_COMPONENTS.includes(f.componentType) && Number(f.autoWrite) === 1 && !f.autoWritePromptId);
        if (missingPromptField) {
            proxy.$modal.msgError('字段「' + (missingPromptField.columnComment || missingPromptField.columnName) + '」已启用自动编写，请先点击【一键生成提示词模板】完成提示词配置');
            return;
        }
    }

    const saveConfirmMsg = '确认保存所有字段配置？' +
        (changedFields.length > 0 ? '共 ' + changedFields.length + ' 项变更' : '') +
        (hasDeleted ? (changedFields.length > 0 ? '，' : '') + deletedFieldIds.value.length + ' 项删除' : '');

    proxy.$modal.confirm(saveConfirmMsg).then(() => {
        // 第1步：批量保存修改的字段
        let savePromise = Promise.resolve();
        if (changedFields.length > 0) {
            const saveData = changedFields.map(f => {
                const data = { ...f };
                delete data._isChanged;
                delete data._tempId;
                delete data._autoInitial;
                // 设计页空值展示为文本选项，保存时显式落库，避免生成页仍按 remote 拉分类树
                if (REMOTE_DATA_COMPONENTS.includes(data.componentType)) {
                    data.optionType = resolveOptionType(data);
                }
                return data;
            });
            savePromise = batchSaveModelColumn(saveData);
        }

        savePromise.then(() => {
            // 第2步：删除已移除的字段
            if (hasDeleted) {
                const deletePromises = deletedFieldIds.value.map(id => delModelColumn(id));
                return Promise.all(deletePromises);
            }
        }).then(() => {
            // 第3步：保存排序
            const sortData = fields.value.map((field, index) => ({
                id: field.id,
                sortOrder: index + 1
            }));
            return updateModelColumnSort(sortData);
        }).then(() => {
            proxy.$modal.msgSuccess('保存成功');
            activeField.value = null;
            deletedFieldIds.value = [];
            getList();
        }).catch(err => {
            proxy.$modal.msgError('保存失败：' + (err.message || '未知错误'));
        });
    }).catch(() => {});
}

/** 左树显示切换：同一模块仅允许一个字段开启 */
function handleIsTreeChange(field) {
    if (field.isTree === 1) {
        fields.value.forEach(f => {
            if (f !== field && f.isTree === 1) {
                f.isTree = 0;
                f._isChanged = true;
            }
        });
    }
    field._isChanged = true;
}

/** 跳转到分类配置页面 */
function handleEditCategory(field) {
    let categoryType = '';
    if (modelTable.value && modelTable.value.tableName) {
        categoryType = `${modelTable.value.tableName}_${field.columnName}`;
    }

    if (categoryType) {
        proxy.$tab.openPage("分类配置", getAppPath('/system/tree'), { categoryType: categoryType });
    } else {
        proxy.$modal.msgWarning("无法找到类别标识，请先保存该字段配置");
    }
}

/** 解析数据源类型：显式 optionType，空值默认为 text */
function resolveOptionType(field) {
    if (!field) return 'text';
    return field.optionType === 'remote' ? 'remote' : 'text';
}

/** 切换数据源类型（写入 optionType 并联动 SQL 类型） */
function handleOptionSourceChange(field, source) {
    field.optionType = source === 'text' ? 'text' : 'remote';
    if (source === 'text') {
        // 文本选项存字面值，物理列改为 VARCHAR
        field.columnType = 'VARCHAR(255)';
        field.isTree = 0;
        if (field.options == null) {
            field.options = '';
        }
    } else {
        // 远程数据源存分类树 ID，恢复为组件类型对应的默认 SQL 类型
        const dict = lc_component_to_mysql_type.value.find(d => d.label === field.componentType);
        field.columnType = dict ? dict.value : 'BIGINT';
    }
    markChanged(field);
}

/** 关联表选择（简化 - 弹出表选择对话框） */
const tableSelectList = ref([]);
const tableSelectLoading = ref(false);
const tableSelectOpen = ref(false);
const tableSelectTotal = ref(0);
const tableSelectQuery = reactive({
    pageNum: 1,
    pageSize: 10,
    moduleName: undefined,
    tableName: undefined
});

function handleSelectRelateTable() {
    tableSelectOpen.value = true;
    loadTableSelectList();
}

function loadTableSelectList(data) {
    if (data) {
        tableSelectQuery.pageNum = data.page;
        tableSelectQuery.pageSize = data.limit;
    }
    tableSelectLoading.value = true;
    listModelTable({
        page: tableSelectQuery.pageNum,
        size: tableSelectQuery.pageSize,
        moduleName: tableSelectQuery.moduleName || undefined,
        tableName: tableSelectQuery.tableName || undefined
    }).then(response => {
        tableSelectList.value = response.data.records || [];
        tableSelectTotal.value = Number(response.data.total) || 0;
        tableSelectLoading.value = false;
    }).catch(() => {
        tableSelectLoading.value = false;
    });
}

/** 查询：回到第 1 页重新加载 */
function handleTableSelectQuery() {
    tableSelectQuery.pageNum = 1;
    loadTableSelectList();
}

function resetTableSelectQuery() {
    tableSelectQuery.moduleName = undefined;
    tableSelectQuery.tableName = undefined;
    tableSelectQuery.pageNum = 1;
    loadTableSelectList();
}

function handleRelateTableSelected(row) {
    activeField.value.relate = row.tableName;
    activeField.value._isChanged = true;
    tableSelectOpen.value = false;
}

// ===== 自动编写配置 =====

/** 一键生成提示词模板对话框状态 */
const promptDialogVisible = ref(false);
const promptDialogData = ref({
    fieldComment: '',
    moduleName: '',
    mode: 'editor',
    subModuleName: '',
    subColumns: [],
    promptId: null
});
let promptDialogField = null;

/** 打开一键生成提示词模板对话框 */
async function handleOpenPromptDialog(field) {
    promptDialogField = field;
    const isRelate = field.componentType === 'input-relate';
    promptDialogData.value = {
        fieldComment: field.columnComment || '',
        moduleName: moduleForm.value.moduleName || modelTable.value.moduleName || '',
        mode: isRelate ? 'relate' : 'editor',
        subModuleName: '',
        subColumns: [],
        promptId: field.autoWritePromptId || null
    };
    if (isRelate) {
        try {
            const sub = await loadRelateSubModule(field);
            if (sub) {
                promptDialogData.value.subModuleName = sub.moduleName;
                promptDialogData.value.subColumns = sub.columns;
            }
        } catch (e) {
            // 子模块信息加载失败不阻断提示词生成
        }
    }
    promptDialogVisible.value = true;
}

/** 加载相关字段对应子模块的模块名称与业务字段清单 */
function loadRelateSubModule(field) {
    const relateTable = field.relate ? String(field.relate).split(',')[0].trim() : '';
    if (!relateTable) return Promise.resolve(null);
    return listModelTable({ page: 1, size: 1, tableName: relateTable }).then(res => {
        const record = (res.data && res.data.records && res.data.records[0]) || null;
        if (!record) return null;
        return listModelColumnWithParam({
            page: 1,
            size: 200,
            tableId: record.id,
            columnCategory: 'business'
        }).then(colRes => ({
            moduleName: record.moduleName || record.tableComment || '',
            columns: (colRes.data && colRes.data.records) || []
        }));
    });
}

/** 提示词模板保存成功：回填字段配置并标记变更 */
function handlePromptSaved(promptId) {
    if (!promptDialogField) return;
    promptDialogField.autoWritePromptId = promptId;
    promptDialogField.autoWrite = 1;
    markChanged(promptDialogField);
    promptDialogField = null;
}

// ===== 模块信息表单方法 =====

/** 加载分类树 */
function loadCategoryTree() {
    categoryTreeLoading.value = true;
    listCategoryTree({ categoryType: 'module_type' }).then(response => {
        categoryOptions.value = proxy.handleTree(response.data, "id");
        categoryTreeLoading.value = false;
    }).catch(() => {
        categoryTreeLoading.value = false;
    });
}

/** 模块名称输入联动生成物理表名 */
function handleModuleFormNameInput(value) {
    if (moduleForm.value.id == null && value) {
        const initials = pinyin(value, { pattern: 'first', type: 'array' }).join('').toLowerCase();
        let safeInitials = initials.replace(/[^a-z0-9]/g, '');
        if (safeInitials) {
            moduleForm.value.tableName = 'lc_' + safeInitials;
        } else {
            moduleForm.value.tableName = '';
        }
    }
}

/** 时间字段变更：与结束时间字段相同时清空结束字段，避免同一字段既作开始又作结束 */
function handleTimeFieldChange(value) {
    if (value && moduleForm.value.displayEndTimeField === value) {
        moduleForm.value.displayEndTimeField = '';
    }
}

/** 启用工作流开关切换 */
function handleModuleFormWorkflowChange(value) {
    if (value === '0') {
        moduleForm.value.flowCode = undefined;
    }
}

/** 打开流程选择弹窗 */
function handleSelectModuleFlow() {
    moduleFlowOpen.value = true;
    getModuleFlowList();
}

/** 查询发布流程列表 */
function getModuleFlowList() {
    moduleFlowLoading.value = true;
    listDefinition({ ...moduleFlowQueryParams, isPublish: 1 }).then(response => {
        moduleFlowList.value = response.rows;
        moduleFlowTotal.value = response.total;
        moduleFlowLoading.value = false;
    }).catch(() => {
        moduleFlowLoading.value = false;
    });
}

/** 选中流程 */
function handleModuleFlowSelected(row) {
    moduleForm.value.flowCode = row.flowCode;
    moduleFlowOpen.value = false;
}

/** 提交模块信息 */
function submitModuleForm() {
    proxy.$refs["moduleFormRef"].validate(valid => {
        if (valid) {
            moduleSubmitting.value = true;
            const payload = { ...moduleForm.value };
            // 与列表展示形式无关的字段配置不落库，避免残留旧值
            if (!TIME_DISPLAY_TYPES.includes(payload.listDisplayType)) {
                payload.displayTimeField = '';
            }
            if (!END_TIME_DISPLAY_TYPES.includes(payload.listDisplayType)) {
                payload.displayEndTimeField = '';
            }
            if (!IMAGE_DISPLAY_TYPES.includes(payload.listDisplayType)) {
                payload.displayImageField = '';
            } else if (!imageFieldOptions.value.some(f => f.columnName === payload.displayImageField)) {
                // 展示形式切换后原字段不再适用（如视频字段切到画廊/图文）时清除，避免残留
                payload.displayImageField = '';
            }
            updateModelTable(payload).then(response => {
                proxy.$modal.msgSuccess("模块信息修改成功");
                moduleSubmitting.value = false;
                // 重新加载模型信息
                if (tableIdParam.value) {
                    getModelTable(tableIdParam.value).then(resp => {
                        modelTable.value = resp.data;
                    });
                }
            }).catch(err => {
                moduleSubmitting.value = false;
                proxy.$modal.msgError('保存失败：' + (err.message || '未知错误'));
            });
        }
    });
}

onMounted(() => {
    initComponentTypes();
    if (tableIdParam.value) {
        getModelTable(tableIdParam.value).then(response => {
            modelTable.value = response.data;
        });
    }
    getList();
    loadCategoryTree();
});
</script>

<style scoped>
.app-container {
    padding: 20px;
    height: 100%;
    display: flex;
    flex-direction: column;
    overflow: hidden;
    background: #f5f7fa;
}

.visual-header {
    background: #fff;
    padding: 20px;
    border-radius: 8px;
    margin-bottom: 20px;
    box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
    flex-shrink: 0;
}

.title {
    font-size: 18px;
    font-weight: 600;
    color: #303133;
    margin: 0 0 8px 0;
}

.subtitle {
    font-size: 14px;
    color: #909399;
    margin: 0;
}

.visual-container {
    flex: 1;
    min-height: 0;
    display: flex;
    gap: 20px;
    overflow: hidden;
}

.left-panel,
.center-panel,
.right-panel {
    background: #fff;
    border-radius: 8px;
    box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
    display: flex;
    flex-direction: column;
    overflow: hidden;
}

.left-panel {
    width: 280px;
    flex-shrink: 0;
}

.center-panel {
    flex: 1;
    min-width: 0;
}

.right-panel {
    width: 340px;
    flex-shrink: 0;
}

.panel-header {
    display: flex;
    align-items: center;
    padding: 14px 16px;
    border-bottom: 1px solid #ebeeef;
    font-weight: 600;
    color: #303133;
    flex-shrink: 0;
}

.panel-header .icon {
    margin-right: 8px;
    color: #409eff;
}

.panel-header .count {
    margin-left: auto;
    font-size: 12px;
    color: #909399;
    font-weight: normal;
    background: #f5f7fa;
    padding: 2px 8px;
    border-radius: 10px;
}

.panel-hint {
    padding: 8px 16px;
    font-size: 12px;
    color: #909399;
    background: #fafafa;
    border-bottom: 1px solid #f0f0f0;
    flex-shrink: 0;
}

.type-list {
    flex: 1;
    overflow-y: auto;
    padding: 4px 6px;
    display: flex;
    flex-wrap: wrap;
    gap: 4px;
    align-content: flex-start;
}

.type-group-header {
    font-size: 12px;
    font-weight: 600;
    color: #606266;
    padding: 10px 8px 4px;
    width: 100%;
}

.type-item {
    display: flex;
    align-items: center;
    width: calc(50% - 2px);
    padding: 8px 8px;
    margin-bottom: 0;
    background: #f8f9fa;
    border-radius: 6px;
    cursor: grab;
    transition: all 0.2s;
    border: 1px solid transparent;
    user-select: none;
}

.type-item:hover {
    background: #f0f5ff;
    border-color: #c6e2ff;
    transform: translateX(2px);
}

.type-item:active {
    cursor: grabbing;
    background: #e6f0ff;
}

.type-icon {
    font-size: 18px;
    color: #409eff;
    margin-right: 10px;
    flex-shrink: 0;
}

.type-info {
    flex: 1;
    min-width: 0;
}

.type-name {
    display: block;
    font-size: 13px;
    color: #303133;
    font-weight: 500;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
}

.type-code {
    display: block;
    font-size: 11px;
    color: #909399;
    margin-top: 2px;
    font-family: monospace;
}

.drop-zone {
    flex: 1;
    overflow-y: auto;
    padding: 12px;
}

.empty-hint {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    height: 200px;
    color: #909399;
    border: 2px dashed #d9d9d9;
    border-radius: 8px;
}

.empty-icon {
    font-size: 48px;
    margin-bottom: 12px;
    color: #c0c4cc;
}

.field-card {
    display: flex;
    align-items: flex-start;
    padding: 10px 12px;
    margin-bottom: 8px;
    background: #fff;
    border-radius: 6px;
    border: 1px solid #e8edf3;
    cursor: pointer;
    transition: all 0.2s;
    position: relative;
}

.field-card:hover {
    border-color: #409eff;
    box-shadow: 0 0 6px rgba(64, 158, 255, 0.12);
}

.field-card.is-active {
    border-color: #409eff;
    background: #f0f7ff;
    box-shadow: 0 0 0 2px rgba(64, 158, 255, 0.2);
}

.field-card.is-drag-over {
    border-color: #67c23a;
    box-shadow: 0 0 0 2px rgba(103, 194, 58, 0.3);
    background: #f0f9eb;
}

.drag-handle {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 20px;
    margin-right: 8px;
    margin-top: 6px;
    color: #c0c4cc;
    cursor: grab;
    flex-shrink: 0;
}

.drag-handle:active {
    cursor: grabbing;
}

.field-content {
    flex: 1;
    min-width: 0;
}

.field-form-item {
    display: flex;
    align-items: center;
    gap: 8px;
}

.field-form-label {
    font-size: 13px;
    color: #606266;
    white-space: nowrap;
    flex-shrink: 0;
    min-width: 60px;
    text-align: right;
}

.field-form-component {
    flex: 1;
    min-width: 0;
}

.field-form-component .el-rate {
    display: flex;
    align-items: center;
}

.field-form-component .el-slider {
    padding-top: 0;
}

.field-hover-actions {
    position: absolute;
    top: 2px;
    right: 4px;
    display: flex;
    gap: 2px;
    background: rgba(255, 255, 255, 0.92);
    border-radius: 4px;
    padding: 2px;
}

.field-detail {
    flex: 1;
    overflow-y: auto;
    padding: 16px;
}

.empty-detail {
    flex: 1;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    color: #909399;
}

.span-badge {
    margin-left: auto;
    flex-shrink: 0;
}

.text-right {
    text-align: right;
}

/* 右侧选项卡样式 */
.right-panel :deep(.el-tabs__header) {
    margin: 0;
    padding: 0 15px;
    border-bottom: 1px solid #ebeeef;
    flex-shrink: 0;
}

.right-panel :deep(.el-tabs__content) {
    flex: 1;
    overflow: hidden;
    display: flex;
    flex-direction: column;
}

.right-panel :deep(.el-tab-pane) {
    flex: 1;
    overflow: hidden;
    display: flex;
    flex-direction: column;
}

.right-tabs {
    display: flex;
    flex-direction: column;
    height: 100%;
}

.module-detail {
    flex: 1;
    overflow-y: auto;
    padding: 16px;
    display: flex;
    flex-direction: column;
}

.module-form-footer {
    padding-top: 16px;
    border-top: 1px solid #ebeeef;
    text-align: center;
    flex-shrink: 0;
}

.auto-write-tip {
    margin-left: 8px;
    font-size: 12px;
    color: #909399;
}

.auto-write-status {
    width: 100%;
    margin-top: 6px;
    font-size: 12px;
    color: #67c23a;
    line-height: 1.6;
    word-break: break-all;
}

.auto-write-status.is-warning {
    color: #e6a23c;
}
</style>
